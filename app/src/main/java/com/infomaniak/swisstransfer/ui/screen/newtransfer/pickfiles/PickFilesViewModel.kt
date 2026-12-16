/*
 * Infomaniak SwissTransfer - Android
 * Copyright (C) 2024-2026 Infomaniak Network SA
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

@file:OptIn(ExperimentalSplittiesApi::class)

package com.infomaniak.swisstransfer.ui.screen.newtransfer.pickfiles

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Email
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infomaniak.core.common.cancellable
import com.infomaniak.core.common.mapSync
import com.infomaniak.core.common.tryCompletingWhileTrue
import com.infomaniak.core.common.utils.isEmailRfc5321Compliant
import com.infomaniak.core.sentry.SentryLog
import com.infomaniak.core.ui.compose.basics.CallableState
import com.infomaniak.core.ui.compose.basics.collectAsState
import com.infomaniak.multiplatform_swisstransfer.common.interfaces.ui.FileUi
import com.infomaniak.multiplatform_swisstransfer.common.matomo.MatomoCategory
import com.infomaniak.multiplatform_swisstransfer.managers.AccountManager
import com.infomaniak.multiplatform_swisstransfer.managers.AppSettingsManager
import com.infomaniak.multiplatform_swisstransfer.utils.FileUtils
import com.infomaniak.swisstransfer.di.IoDispatcher
import com.infomaniak.swisstransfer.ui.MatomoSwissTransfer
import com.infomaniak.swisstransfer.ui.screen.main.settings.DownloadLimitOption
import com.infomaniak.swisstransfer.ui.screen.main.settings.DownloadLimitOption.Companion.toTransferOption
import com.infomaniak.swisstransfer.ui.screen.main.settings.EmailLanguageOption
import com.infomaniak.swisstransfer.ui.screen.main.settings.EmailLanguageOption.Companion.toTransferOption
import com.infomaniak.swisstransfer.ui.screen.main.settings.ValidityPeriodOption
import com.infomaniak.swisstransfer.ui.screen.main.settings.components.SettingOption
import com.infomaniak.swisstransfer.ui.screen.newtransfer.NewTransferOpenManager
import com.infomaniak.swisstransfer.ui.screen.newtransfer.PickedFile
import com.infomaniak.swisstransfer.ui.screen.newtransfer.ThumbnailsLocalStorage
import com.infomaniak.swisstransfer.ui.screen.newtransfer.pickfiles.PickFilesViewModel.CanSendStatus
import com.infomaniak.swisstransfer.ui.screen.newtransfer.pickfiles.PickFilesViewModel.CanSendStatus.Issue
import com.infomaniak.swisstransfer.ui.screen.newtransfer.pickfiles.components.TransferTypeUi
import com.infomaniak.swisstransfer.ui.screen.newtransfer.pickfiles.components.TransferTypeUi.Companion.toTransferTypeUi
import com.infomaniak.swisstransfer.ui.utils.AccountUtils
import com.infomaniak.swisstransfer.ui.utils.GetSetCallbacks
import com.infomaniak.swisstransfer.ui.utils.isGuest
import com.infomaniak.swisstransfer.upload.NewTransferParams
import com.infomaniak.swisstransfer.upload.UploadForegroundService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.Channel.Factory.CONFLATED
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import splitties.coroutines.repeatWhileActive
import splitties.experimental.ExperimentalSplittiesApi
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class PickFilesViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val accountUtils: AccountUtils,
    private val accountManager: AccountManager,
    private val appSettingsManager: AppSettingsManager,
    private val newTransferOpenManager: NewTransferOpenManager,
    private val savedStateHandle: SavedStateHandle,
    private val thumbnailsLocalStorage: ThumbnailsLocalStorage,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    val canSendStatusFlow: StateFlow<CanSendStatus>

    fun send() = sendRequest()
    fun isReadyToSend() = sendRequest.isAwaitingCall

    val filesDetailsUiState: StateFlow<FilesDetailsUiState>

    val openFilePickerEvent: ReceiveChannel<MatomoCategory?>

    val importedFilesDebounced: StateFlow<List<FileUi>>

    val selectedTransferTypeFlow = savedStateHandle.getStateFlow(SELECTED_TRANSFER_TYPE, TransferTypeUi.Link)
    val transferType by selectedTransferTypeFlow.collectAsState()

    fun importUris(uris: List<Uri>) {
        UploadForegroundService.addFiles(uris)
    }

    fun removeFileByUri(uriString: String) {
        UploadForegroundService.removeFiles(listOf(uriString.toUri()))
        viewModelScope.launch {
            thumbnailsLocalStorage.removeThumbnailForOngoingTransfer(uriString)
        }
    }

    private val sendRequest = CallableState<Unit>()
    private val _openFilePickerEvent: Channel<MatomoCategory?> = Channel<MatomoCategory?>(capacity = CONFLATED).also { openFilePickerEvent = it }

    sealed interface CanSendStatus {
        data object Yes : CanSendStatus
        data class No(val issues: Set<Issue>) : CanSendStatus

        sealed interface Issue {
            data object UploadOngoing : Issue
            sealed interface Files : Issue {
                data object Processing : Files
                data object NonePicked : Files
                data class MaxSizeExceeded(val actualSize: Long, val maxSize: Long) : Files
                data class MaxCountExceeded(val maxCount: Int) : Files
            }

            enum class Email : Issue {
                AuthorUnspecified, AuthorInvalid, NoValidatedRecipients,
            }
        }
    }

    sealed interface FilesDetailsUiState {
        data object EmptyFiles : FilesDetailsUiState
        data class Success(val files: List<FileUi>) : FilesDetailsUiState
    }

    //region Transfer Author Email
    private val isGuestUser: Boolean by accountUtils.currentUserFlow.map { it.isGuest() }.collectAsState(initialValue = false)
    private val transferAuthorEmailState = mutableStateOf("")
    private var transferAuthorEmail by transferAuthorEmailState
    private val isAuthorEmailInvalid by derivedStateOf { !transferAuthorEmail.isEmailRfc5321Compliant() }
    //endregion

    //region Recipient Email
    private var recipientEmail by mutableStateOf("")
    private val isRecipientEmailInvalid by derivedStateOf { !recipientEmail.trim().isEmailRfc5321Compliant() }
    private var validatedRecipientsEmails by mutableStateOf<Set<String>>(emptySet())

    private fun String.isValidEmail(): Boolean = isNotEmpty() && isEmailRfc5321Compliant()
    //endregion

    //region Transfer title
    val transferTitleState = mutableStateOf("")
    private var transferTitle by transferTitleState
    //endregion

    //region Transfer Message
    private var transferMessage by mutableStateOf("")
    val transferMessageCallbacks = GetSetCallbacks(get = { transferMessage }, set = { transferMessage = it })
    //endregion

    //region Password
    private var transferPassword by mutableStateOf("")
    private val isPasswordValid by derivedStateOf { transferPassword.length in PASSWORD_MIN_LENGTH..PASSWORD_MAX_LENGTH }
    //endregion

    private var isFirstViewModelCreation: Boolean
        get() = savedStateHandle[IS_VIEW_MODEL_RESTORED_KEY] ?: true
        set(value) {
            savedStateHandle[IS_VIEW_MODEL_RESTORED_KEY] = value
        }

    init {
        canSendStatusFlow = buildCanSendStatusFlow()

        val pickedFilesFlow = UploadForegroundService.pickedFilesFlow.mapSync { pickedFiles ->
            pickedFiles.map { it.toFileUiModel() }
        }

        filesDetailsUiState = pickedFilesFlow.map { pickedFiles ->
            when {
                pickedFiles.isEmpty() -> FilesDetailsUiState.EmptyFiles
                else -> FilesDetailsUiState.Success(pickedFiles)
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = FilesDetailsUiState.Success(emptyList()),
        )

        @OptIn(FlowPreview::class)
        importedFilesDebounced = pickedFilesFlow.debounce(50.milliseconds).stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = emptyList(),
        )

        viewModelScope.launch {
            accountUtils.currentUserFlow.mapNotNull { it?.email }.distinctUntilChanged().collect { userEmail ->
                transferAuthorEmail = userEmail
            }
        }
        viewModelScope.launch { handleSessionStart() }
        viewModelScope.launch(ioDispatcher) {
            if (isFirstViewModelCreation) {
                // Remove old persisted data in case our process was killed, to start with a clean slate.
                removeOldData()

                // Set default values to advanced transfer options. This need to be done here in the `init`,
                // because we only want to do it once. If we come back from a cancelled or edited transfer,
                // we don't want to erase user's choices about advanced transfer options.
                initTransferOptionsValues()

                retrieveLastAuthorEmail()
            }

            val wasFirstViewModelCreation = isFirstViewModelCreation
            launch {
                var isFirstOpen = wasFirstViewModelCreation
                repeatWhileActive {
                    handleOpenReason(isFirstOpen)
                    isFirstOpen = false
                }
            }

            isFirstViewModelCreation = false
        }
    }

    private fun isAuthorEmailRequired(): Boolean = isGuestUser || transferType == TransferTypeUi.Mail

    private fun buildCanSendStatusFlow(): StateFlow<CanSendStatus> {
        val isHandlingPickedFiles by UploadForegroundService.isHandlingPickedFilesFlow.collectAsState()
        val uploadOngoing by UploadForegroundService.uploadStateFlow.mapSync { it != null }.collectAsState()
        val pickedFilesIssues by pickedFilesIssues().collectAsState()
        return snapshotFlow {
            val issues: Set<Issue> = buildSet {
                if (uploadOngoing) add(Issue.UploadOngoing)
                if (isHandlingPickedFiles) add(Issue.Files.Processing)
                addAll(pickedFilesIssues)
                if (isAuthorEmailRequired()) {
                    if (transferAuthorEmail.isEmpty()) add(Issue.Email.AuthorUnspecified)
                    if (isAuthorEmailInvalid) add(Issue.Email.AuthorInvalid)
                }
                if (transferType == TransferTypeUi.Mail) {
                    val hasValidRecipient = validatedRecipientsEmails.isNotEmpty() || recipientEmail.trim().isValidEmail()
                    if (!hasValidRecipient) add(Issue.Email.NoValidatedRecipients)
                }
            }
            if (issues.isEmpty()) CanSendStatus.Yes else CanSendStatus.No(issues)
        }.stateIn(viewModelScope, SharingStarted.Lazily, initialValue = CanSendStatus.No(emptySet()))
    }

    private fun pickedFilesIssues(
        maxFilesSize: Long = FileUtils.MAX_FILES_SIZE,
        maxFilesCount: Int = FileUtils.MAX_FILE_COUNT
    ): StateFlow<Set<Issue>> = UploadForegroundService.pickedFilesFlow.mapSync { pickedFiles ->
        if (pickedFiles.isEmpty()) {
            setOf(Issue.Files.NonePicked)
        } else buildSet {
            if (pickedFiles.size > maxFilesCount) add(Issue.Files.MaxCountExceeded(maxFilesCount))
            val totalSize = pickedFiles.sumOf { it.size }
            if (totalSize > maxFilesSize) add(Issue.Files.MaxSizeExceeded(actualSize = totalSize, maxSize = maxFilesSize))
        }
    }

    private suspend fun handleSessionStart() {
        canSendStatusFlow.map { it == CanSendStatus.Yes }.tryCompletingWhileTrue {
            repeatWhileActive {
                sendRequest.awaitOneCall()
                validateCurrentRecipientEmail()
                val newTransferParams = extractNewTransferParams()
                appSettingsManager.setLastAuthorEmail(newTransferParams.authorEmail)
                MatomoSwissTransfer.trackNewTransferDataEvent(selectedTransferTypeFlow.value.dbValue.matomoName)
                UploadForegroundService.commitUploadSession(newTransferParams)
            }
        }
    }

    private fun validateCurrentRecipientEmail() {
        if (selectedTransferTypeFlow.value != TransferTypeUi.Mail) return
        val trimmedText = recipientEmail.trim()
        if (trimmedText.isValidEmail()) {
            validatedRecipientsEmails = validatedRecipientsEmails + trimmedText
            recipientEmail = ""
        }
    }

    private suspend fun removeOldData() {
        thumbnailsLocalStorage.removeOngoingThumbnailsFolder()
    }

    private suspend fun retrieveLastAuthorEmail() {
        appSettingsManager.appSettings.first()?.lastAuthorEmail?.let {
            transferAuthorEmail = it
        }
    }

    private suspend fun handleOpenReason(isFirstOpen: Boolean) {
        when (val reason = newTransferOpenManager.readOpenReason()) {
            is NewTransferOpenManager.Reason.ExternalShareIncoming -> importUris(reason.uris)
            is NewTransferOpenManager.Reason.Other -> {
                val noUploadOngoing = UploadForegroundService.uploadStateFlow.value == null
                val hasNoPickedFiles = with(UploadForegroundService) {
                    pickedFilesFlow.value.isEmpty() && !isHandlingPickedFilesFlow.value
                }
                if (shouldOpenStartupFilePicker(noUploadOngoing, hasNoPickedFiles, isFirstOpen)) {
                    _openFilePickerEvent.send(reason.importOrigin)
                }
            }
        }
    }

    private suspend fun extractNewTransferParams() = NewTransferParams(
        validityPeriod = checkNotNull(selectedValidityPeriodOption.value) {
            "A transfer duration must be selected before sending"
        }.apiValue,
        authorEmail = if (isAuthorEmailRequired()) transferAuthorEmail.trim() else "",
        password = if (selectedPasswordOption.value == PasswordTransferOption.ACTIVATED) transferPassword else NO_PASSWORD,
        title = transferTitle,
        message = transferMessage,
        downloadCountLimit = selectedDownloadLimitOption.value.apiValue,
        languageCode = selectedLanguageOption.value.apiValue,
        recipientsEmails = if (selectedTransferTypeFlow.value == TransferTypeUi.Mail) validatedRecipientsEmails else emptySet(),
        type = selectedTransferTypeFlow.value,
        organizationAccountId = selectedOrganizationAccountId.value ?: accountManager.selectedOrganizationAccount().first()?.id,
    )

    //region Transfer Type

    fun selectTransferType(type: TransferTypeUi) {
        savedStateHandle[SELECTED_TRANSFER_TYPE] = type
        viewModelScope.launch(ioDispatcher) { appSettingsManager.setLastTransferType(type.dbValue) }
    }
//endregion

    //region Transfer Options
    val selectedOrganizationAccountId: StateFlow<Long?> = savedStateHandle.getStateFlow(
        key = SELECTED_ORGANIZATION_ACCOUNT_KEY,
        initialValue = null,
    )

    val selectedValidityPeriodOption = savedStateHandle.getStateFlow<ValidityPeriodOption?>(
        key = SELECTED_VALIDITY_PERIOD_KEY,
        initialValue = null,
    )

    val selectedDownloadLimitOption = savedStateHandle.getStateFlow(
        key = SELECTED_DOWNLOAD_LIMIT_KEY,
        initialValue = DownloadLimitOption.TWO_HUNDRED_FIFTY,
    )

    val selectedPasswordOption = savedStateHandle.getStateFlow(
        key = SELECTED_PASSWORD_OPTION_KEY,
        initialValue = PasswordTransferOption.NONE,
    )

    val selectedLanguageOption = savedStateHandle.getStateFlow(
        key = SELECTED_LANGUAGE_KEY,
        initialValue = EmailLanguageOption.FRENCH,
    )

    fun selectOrganizationAccount(organizationAccountId: Long) {
        savedStateHandle[SELECTED_ORGANIZATION_ACCOUNT_KEY] = organizationAccountId
    }

    private fun selectTransferValidityPeriod(validityPeriodOption: ValidityPeriodOption) {
        savedStateHandle[SELECTED_VALIDITY_PERIOD_KEY] = validityPeriodOption
    }

    private fun selectTransferDownloadLimit(downloadLimit: DownloadLimitOption) {
        savedStateHandle[SELECTED_DOWNLOAD_LIMIT_KEY] = downloadLimit
    }

    private fun selectTransferPasswordOption(passwordOption: PasswordTransferOption) {
        savedStateHandle[SELECTED_PASSWORD_OPTION_KEY] = passwordOption
    }

    private fun selectTransferLanguage(language: EmailLanguageOption) {
        savedStateHandle[SELECTED_LANGUAGE_KEY] = language
    }

    fun getEmailTextFieldCallbacks(): EmailTextFieldCallbacks {
        return EmailTextFieldCallbacks(
            transferAuthorEmail = transferAuthorEmailState,
            isAuthorEmailInvalid = { isAuthorEmailInvalid },
            recipientEmail = GetSetCallbacks(get = { recipientEmail }, set = { recipientEmail = it }),
            isRecipientEmailInvalid = { isRecipientEmailInvalid },
            validatedRecipientsEmails = GetSetCallbacks(
                get = { validatedRecipientsEmails },
                set = { validatedRecipientsEmails = it },
            ),
        )
    }

    private fun initTransferOptionsValues() {
        viewModelScope.launch(ioDispatcher) {
            accountManager.selectedOrganizationAccount().first()?.id?.let(::selectOrganizationAccount)

            appSettingsManager.getAppSettings()?.let {
                selectTransferDownloadLimit(it.downloadLimit.toTransferOption())
                selectTransferLanguage(it.emailLanguage.toTransferOption())
                selectTransferType(it.lastTransferType.toTransferTypeUi())
            } ?: run {
                SentryLog.e(TAG, "AppSettings is null in ImportFilesScreen, it should not happened")
                selectTransferDownloadLimit(DownloadLimitOption.TWO_HUNDRED_FIFTY)
                selectTransferLanguage(EmailLanguageOption.FRENCH)
            }
        }
    }

    fun getTransferOptionsCallbacks(transferOptionsStates: () -> List<TransferOptionState>): TransferOptionsCallbacks {
        return TransferOptionsCallbacks(
            transferOptionsStates = transferOptionsStates,
            onTransferOptionValueSelected = ::onTransferOptionValueSelected,
            password = GetSetCallbacks(
                get = { transferPassword },
                set = { transferPassword = it },
            ),
            isPasswordValid = { isPasswordValid },
        )
    }

    private fun onTransferOptionValueSelected(option: SettingOption) {
        when (option) {
            is ValidityPeriodOption -> selectTransferValidityPeriod(option)
            is DownloadLimitOption -> selectTransferDownloadLimit(option)
            is PasswordTransferOption -> selectTransferPasswordOption(option)
            is EmailLanguageOption -> selectTransferLanguage(option)
        }
    }

    fun processContactPickerResultUri(pickedContactUri: Uri) {
        viewModelScope.launch {
            runCatching {
                addContactEmail(pickedContactUri, appContext)
            }.cancellable().onFailure { exception ->
                SentryLog.e(TAG, "Error while importing contacts from picker result", exception)
            }
        }
    }

    private suspend fun addContactEmail(pickedContactUri: Uri, context: Context) {
        val contacts = queryContacts(pickedContactUri, context)
        val newEmails = contacts.values.flatMapTo(mutableSetOf()) { contact ->
            contact.emails.mapNotNull { email ->
                email.trim().takeIf { it.isValidEmail() }
            }
        }

        validatedRecipientsEmails = validatedRecipientsEmails + newEmails
    }

    private suspend fun queryContacts(
        pickedContactUri: Uri,
        context: Context,
    ): Map<String, Contact> = withContext(ioDispatcher) {
        val projection = arrayOf(Email.LOOKUP_KEY, Email.ADDRESS)
        val contactsMap = mutableMapOf<String, Contact>()

        context.contentResolver.query(pickedContactUri, projection, null, null, null)?.use { cursor ->
            val lookupKeyIndex = cursor.getColumnIndex(Email.LOOKUP_KEY)
            val addressIndex = cursor.getColumnIndex(Email.ADDRESS)

            if (lookupKeyIndex == -1 || addressIndex == -1) {
                SentryLog.e(TAG, "Invalid projection, missing columns.")
                return@use
            }

            while (cursor.moveToNext()) {
                val lookupKey = cursor.getString(lookupKeyIndex)?.takeIf { it.isNotBlank() } ?: continue
                val email = cursor.getString(addressIndex)?.takeIf { it.isNotBlank() } ?: continue

                val current = contactsMap[lookupKey] ?: Contact(lookupKey = lookupKey, emails = emptyList())
                contactsMap[lookupKey] = current.copy(emails = current.emails + email)
            }
        }
        contactsMap
    }

    private data class Contact(
        val lookupKey: String,
        val emails: List<String>,
    )
//endregion

    companion object {
        fun shouldOpenStartupFilePicker(noUploadOngoing: Boolean, hasNoPickedFiles: Boolean, isFirstOpen: Boolean): Boolean {
            return noUploadOngoing && hasNoPickedFiles && isFirstOpen
        }

        private val TAG = PickFilesViewModel::class.java.simpleName

        private const val PASSWORD_MIN_LENGTH = 6
        private const val PASSWORD_MAX_LENGTH = 25

        private const val IS_VIEW_MODEL_RESTORED_KEY = "IS_VIEW_MODEL_RESTORED_KEY"
        private const val SELECTED_TRANSFER_TYPE = "SELECTED_TRANSFER_TYPE"
        private const val SELECTED_VALIDITY_PERIOD_KEY = "SELECTED_VALIDITY_PERIOD_KEY"
        private const val SELECTED_DOWNLOAD_LIMIT_KEY = "SELECTED_DOWNLOAD_LIMIT_KEY"
        private const val SELECTED_PASSWORD_OPTION_KEY = "SELECTED_PASSWORD_OPTION_KEY"
        private const val SELECTED_LANGUAGE_KEY = "SELECTED_TRANSFER_LANGUAGE_KEY"
        private const val SELECTED_ORGANIZATION_ACCOUNT_KEY = "SELECTED_ORGANIZATION_ACCOUNT_KEY"

        private const val NO_PASSWORD = ""
    }
}

fun CanSendStatus.hasIssue(issue: Issue): Boolean = this is CanSendStatus.No && issue in issues

inline fun <reified T : Issue> CanSendStatus.findIssueOrNull(): T? = when (this) {
    is CanSendStatus.Yes -> null
    is CanSendStatus.No -> issues.firstNotNullOfOrNull { it as? T }
}

private fun PickedFile.toFileUiModel(): FileUi {
    val uriString = uri.toString()
    return FileUi(
        uid = uriString,
        fileName = name,
        path = null,
        isFolder = false,
        fileSize = size,
        mimeType = mimeType,
        localPath = uriString,
        thumbnailPath = uriString
    )
}
