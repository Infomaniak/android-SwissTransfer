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
package com.infomaniak.swisstransfer.ui.screen.newtransfer.pickfiles

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.Intent.ACTION_PICK
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Email
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infomaniak.core.auth.models.user.User
import com.infomaniak.core.common.mapSync
import com.infomaniak.core.permissionmanager.rationale.RationalePermissionManagerState
import com.infomaniak.core.ui.compose.bottomstickybuttonscaffolds.BottomStickyButtonScaffold
import com.infomaniak.core.ui.compose.margin.Margin
import com.infomaniak.core.ui.compose.preview.PreviewAllWindows
import com.infomaniak.core.ui.compose.preview.previewparameter.UserListPreviewParameterProvider
import com.infomaniak.multiplatform_swisstransfer.common.interfaces.ui.FileUi
import com.infomaniak.multiplatform_swisstransfer.common.matomo.MatomoCategory
import com.infomaniak.multiplatform_swisstransfer.common.matomo.MatomoName
import com.infomaniak.multiplatform_swisstransfer.common.matomo.MatomoScreen
import com.infomaniak.multiplatform_swisstransfer.database.models.OrganizationAccount
import com.infomaniak.swisstransfer.R
import com.infomaniak.swisstransfer.ui.LocalUser
import com.infomaniak.swisstransfer.ui.MatomoSwissTransfer
import com.infomaniak.swisstransfer.ui.components.ButtonType
import com.infomaniak.swisstransfer.ui.components.LargeButton
import com.infomaniak.swisstransfer.ui.components.OrganizationSwitcherBottomSheet
import com.infomaniak.swisstransfer.ui.components.OrganizationSwitcherViewModel
import com.infomaniak.swisstransfer.ui.components.SwissTransferTextField
import com.infomaniak.swisstransfer.ui.components.SwissTransferTopAppBar
import com.infomaniak.swisstransfer.ui.components.TopAppBarButtons
import com.infomaniak.swisstransfer.ui.images.AppImages.AppIcons
import com.infomaniak.swisstransfer.ui.images.icons.PersonsCircleAdd
import com.infomaniak.swisstransfer.ui.previewparameter.filesPreviewData
import com.infomaniak.swisstransfer.ui.screen.main.settings.DownloadLimitOption
import com.infomaniak.swisstransfer.ui.screen.main.settings.EmailLanguageOption
import com.infomaniak.swisstransfer.ui.screen.main.settings.ValidityPeriodOption
import com.infomaniak.swisstransfer.ui.screen.main.settings.components.SettingOption
import com.infomaniak.swisstransfer.ui.screen.newtransfer.pickfiles.PickFilesViewModel.CanSendStatus
import com.infomaniak.swisstransfer.ui.screen.newtransfer.pickfiles.components.EmailAddressTextField
import com.infomaniak.swisstransfer.ui.screen.newtransfer.pickfiles.components.ImportedFilesCard
import com.infomaniak.swisstransfer.ui.screen.newtransfer.pickfiles.components.PasswordOptionAlertDialog
import com.infomaniak.swisstransfer.ui.screen.newtransfer.pickfiles.components.TransferOptionType
import com.infomaniak.swisstransfer.ui.screen.newtransfer.pickfiles.components.TransferOptionsTypes
import com.infomaniak.swisstransfer.ui.screen.newtransfer.pickfiles.components.TransferTypeButtons
import com.infomaniak.swisstransfer.ui.screen.newtransfer.pickfiles.components.TransferTypeUi
import com.infomaniak.swisstransfer.ui.theme.Dimens
import com.infomaniak.swisstransfer.ui.theme.SwissTransferTheme
import com.infomaniak.swisstransfer.ui.utils.GetSetCallbacks
import com.infomaniak.swisstransfer.ui.utils.hasAccount
import com.infomaniak.swisstransfer.ui.utils.isGuest
import com.infomaniak.swisstransfer.ui.utils.showToast
import com.infomaniak.swisstransfer.upload.UploadForegroundService
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.launch

private val HORIZONTAL_PADDING = Margin.Medium

@Composable
fun PickFilesScreen(
    pickFilesViewModel: PickFilesViewModel,
    exitNewTransfer: () -> Unit,
    navigateToUploadProgress: () -> Unit,
    navigateToFilesDetails: () -> Unit,
    notificationPermissionManager: RationalePermissionManagerState,
    organizationSwitcherViewModel: OrganizationSwitcherViewModel = hiltViewModel<OrganizationSwitcherViewModel>(),
) {
    val context = LocalContext.current

    val files by pickFilesViewModel.importedFilesDebounced.collectAsStateWithLifecycle()
    val canSendStatus: CanSendStatus by pickFilesViewModel.canSendStatusFlow.collectAsState()

    val selectedTransferType: TransferTypeUi by pickFilesViewModel.selectedTransferTypeFlow.collectAsStateWithLifecycle()

    val selectedOrganization by organizationSwitcherViewModel.selectedOrganization.collectAsStateWithLifecycle()
    val organizations by organizationSwitcherViewModel.organizations.collectAsStateWithLifecycle()

    val validityPeriod: ValidityPeriodOption? by pickFilesViewModel.selectedValidityPeriodOption.collectAsStateWithLifecycle()
    val downloadLimit: DownloadLimitOption by pickFilesViewModel.selectedDownloadLimitOption.collectAsStateWithLifecycle()
    val passwordOption: PasswordTransferOption by pickFilesViewModel.selectedPasswordOption.collectAsStateWithLifecycle()
    val emailLanguage: EmailLanguageOption by pickFilesViewModel.selectedLanguageOption.collectAsStateWithLifecycle()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = pickFilesViewModel::importUris,
    )

    fun pickFiles(matomoCategory: MatomoCategory?) {
        try {
            filePickerLauncher.launch(arrayOf("*/*"))
            matomoCategory?.let { MatomoSwissTransfer.trackEvent(it, MatomoName.AddFromDocumentPicker) }
        } catch (_: ActivityNotFoundException) {
            context.showToast(R.string.startActivityCantHandleAction)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    val emailTextFieldCallbacks = pickFilesViewModel.getEmailTextFieldCallbacks()

    fun exit() {
        exitNewTransfer()
        UploadForegroundService.removeAllFiles()
    }

    BackHandler { exit() }

    HandleStartupFilePick(pickFilesViewModel.openFilePickerEvent, ::pickFiles)

    LaunchedEffect(Unit) {
        MatomoSwissTransfer.trackScreen(MatomoScreen.NewTransfer)
        UploadForegroundService.uploadStateFlow.mapSync { it != null }.collect { isUploadOngoing ->
            if (isUploadOngoing) {
                navigateToUploadProgress()
            }
        }
    }

    val transferOptionsCallbacks: TransferOptionsCallbacks = pickFilesViewModel.getTransferOptionsCallbacks(
        transferOptionsStates = {
            listOfNotNull(
                transferOptionState(TransferOptionType.SEND_WITH, isDisplayed = organizations.size > 1) {
                    selectedOrganization?.let(::OrganizationTransferOption)
                },
                transferOptionState(TransferOptionType.VALIDITY_DURATION) { validityPeriod },
                transferOptionState(TransferOptionType.DOWNLOAD_NUMBER_LIMIT) { downloadLimit },
                transferOptionState(TransferOptionType.PASSWORD) { passwordOption },
                transferOptionState(TransferOptionType.LANGUAGE, isDisplayed = selectedTransferType == TransferTypeUi.Mail) {
                    emailLanguage
                },
            )
        },
    )

    PickFilesScreen(
        files = { files },
        canSendStatus = { canSendStatus },
        onTransferTitleChange = { pickFilesViewModel.transferTitleState.value = it },
        emailTextFieldCallbacks = emailTextFieldCallbacks,
        transferMessageCallbacks = pickFilesViewModel.transferMessageCallbacks,
        selectedTransferType = GetSetCallbacks(
            get = { selectedTransferType },
            set = { type ->
                MatomoSwissTransfer.trackTransferTypeEvent(type.dbValue.matomoName)
                pickFilesViewModel.selectTransferType(type)
            },
        ),
        transferOptionsCallbacks = transferOptionsCallbacks,
        organizationSwitcherBottomSheet = { closeBottomSheet ->
            OrganizationSwitcherBottomSheet(
                onOrganizationClicked = { organization ->
                    pickFilesViewModel.selectOrganizationAccount(organization.id)
                    organizationSwitcherViewModel.switchToOrganization(organization.id)
                },
                closeBottomSheet = closeBottomSheet,
                organizations = organizations,
                selectedOrganizationId = selectedOrganization?.id,
            )
        },
        pickFiles = { pickFiles(MatomoCategory.ImportFileFromNewTransfer) },
        selectContact = pickFilesViewModel::processContactPickerResultUri,
        exitNewTransfer = { exit() },
        onSendButtonClick = {
            notificationPermissionManager.requestPermissionOrShowRationaleIfNeeded()
            // Notification permission is optional, so we don’t wait for the result
            pickFilesViewModel.send()
        },
        isAwaitingSend = { pickFilesViewModel.isReadyToSend() },
        snackbarHostState = snackbarHostState,
        navigateToFilesDetails = navigateToFilesDetails,
    )
}

@Composable
private fun HandleStartupFilePick(openFilePickerEvent: ReceiveChannel<MatomoCategory?>, pickFiles: (MatomoCategory?) -> Unit) {
    LaunchedEffect(pickFiles) {
        openFilePickerEvent.consumeEach { pickFiles(it) }
    }
}

@Composable
internal fun PickFilesScreen(
    files: () -> List<FileUi>,
    canSendStatus: () -> CanSendStatus,
    onTransferTitleChange: (String) -> Unit,
    emailTextFieldCallbacks: EmailTextFieldCallbacks,
    transferMessageCallbacks: GetSetCallbacks<String>,
    selectedTransferType: GetSetCallbacks<TransferTypeUi>,
    transferOptionsCallbacks: TransferOptionsCallbacks,
    pickFiles: () -> Unit,
    selectContact: (Uri) -> Unit,
    exitNewTransfer: () -> Unit,
    isAwaitingSend: () -> Boolean,
    onSendButtonClick: () -> Unit,
    snackbarHostState: SnackbarHostState,
    navigateToFilesDetails: () -> Unit,
    organizationSwitcherBottomSheet: @Composable (closeBottomSheet: () -> Unit) -> Unit = {},
) {

    val shouldShowEmailAddressesFields by remember { derivedStateOf { selectedTransferType.get() == TransferTypeUi.Mail } }
    var isSelectingValidityPeriodToSend by rememberSaveable { mutableStateOf(false) }

    BottomStickyButtonScaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            SwissTransferTopAppBar(
                titleRes = R.string.importFilesScreenTitle,
                actions = { TopAppBarButtons.Close(onClick = { exitNewTransfer() }) }
            )
        },
        topButton = { modifier ->
            SendButton(
                modifier = modifier,
                canSendStatus = canSendStatus,
                expectsClick = isAwaitingSend,
                onClick = {
                    if (transferOptionsCallbacks.settingStateOf(TransferOptionType.VALIDITY_DURATION) == null) {
                        isSelectingValidityPeriodToSend = true
                    } else {
                        onSendButtonClick()
                    }
                },
            )
        },
        content = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                val horizontalPaddingModifier = Modifier.padding(horizontal = HORIZONTAL_PADDING)
                SendByOptions(selectedTransferType, horizontalPaddingModifier)
                FilesToImport(files, canSendStatus, navigateToFilesDetails, pickFiles, horizontalPaddingModifier)
                Spacer(Modifier.height(Margin.Medium))
                ImportTextFields(
                    onTransferTitleChange = onTransferTitleChange,
                    emailTextFieldCallbacks = emailTextFieldCallbacks,
                    transferMessageCallbacks = transferMessageCallbacks,
                    shouldShowEmailAddressesFields = { shouldShowEmailAddressesFields },
                    selectContact = selectContact,
                    snackbarHostState = snackbarHostState,
                    modifier = horizontalPaddingModifier,
                )
                TransferOptions(transferOptionsCallbacks, organizationSwitcherBottomSheet, horizontalPaddingModifier)
            }
        },
        snackbarHostState = snackbarHostState,
    )

    if (isSelectingValidityPeriodToSend) {
        ValidityPeriodBottomSheet(
            initialValue = transferOptionsCallbacks.settingStateOf(TransferOptionType.VALIDITY_DURATION),
            confirmationButtonTitle = stringResource(R.string.transferSendButton),
            onOptionClicked = {
                transferOptionsCallbacks.onTransferOptionValueSelected(it)
                onSendButtonClick()
            },
            closeBottomSheet = { isSelectingValidityPeriodToSend = false },
        )
    }
}

@Composable
private fun FilesToImport(
    files: () -> List<FileUi>,
    canSendStatus: () -> CanSendStatus,
    navigateToFilesDetails: () -> Unit,
    pickFiles: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        PickFilesTitle(R.string.myFilesTitle)
        ImportedFilesCard(
            files,
            canSendStatus,
            pickFiles,
            navigateToFilesDetails,
        )
    }
}

@Composable
private fun ImportTextFields(
    onTransferTitleChange: (String) -> Unit,
    snackbarHostState: SnackbarHostState,
    emailTextFieldCallbacks: EmailTextFieldCallbacks,
    transferMessageCallbacks: GetSetCallbacks<String>,
    shouldShowEmailAddressesFields: () -> Boolean,
    selectContact: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textFieldSpacing = Margin.Medium
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(textFieldSpacing),
    ) {
        SwissTransferTextField(
            modifier = Modifier.fillMaxWidth(),
            label = stringResource(R.string.transferTitlePlaceholder),
            isRequired = false,
            maxLineNumber = 1,
            onValueChange = onTransferTitleChange,
        )

        EmailAddressesTextFields(
            emailTextFieldCallbacks = emailTextFieldCallbacks,
            shouldShowRecipientsField = shouldShowEmailAddressesFields,
            textFieldSpacing = textFieldSpacing,
            selectContact = selectContact,
            snackbarHostState = snackbarHostState,
            modifier = Modifier.fillMaxWidth(),
        )

        SwissTransferTextField(
            modifier = Modifier.fillMaxWidth(),
            label = stringResource(R.string.transferMessagePlaceholder),
            isRequired = false,
            minLineNumber = 3,
            capitalization = KeyboardCapitalization.Sentences,
            onValueChange = transferMessageCallbacks.set,
        )
    }
}

@Composable
private fun EmailAddressesTextFields(
    emailTextFieldCallbacks: EmailTextFieldCallbacks,
    shouldShowRecipientsField: () -> Boolean,
    textFieldSpacing: Dp,
    selectContact: (Uri) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) = with(emailTextFieldCallbacks) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val contactRetrievalError = stringResource(R.string.errorContactPicker)

    fun buildPickEmailContactIntent(): Intent = Intent(ACTION_PICK, Email.CONTENT_URI).apply {
        putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
    }

    fun handlePickedContacts(result: ActivityResult) {
        if (result.resultCode != Activity.RESULT_OK || result.data == null) {
            scope.launch { snackbarHostState.showSnackbar(contactRetrievalError) }
            return
        }
        val dataIntent = result.data ?: return

        dataIntent.clipData?.let { clipData ->
            for (i in 0 until clipData.itemCount) {
                clipData.getItemAt(i).uri?.let { uri -> selectContact(uri) }
            }
        } ?: dataIntent.data?.let { uri -> selectContact(uri) }
    }

    fun launchPickContactSafely(launcher: ActivityResultLauncher<Intent>) {
        try {
            launcher.launch(buildPickEmailContactIntent())
        } catch (_: ActivityNotFoundException) {
            context.showToast(R.string.startActivityCantHandleAction)
        }
    }

    val pickContactLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = ::handlePickedContacts,
    )

    val showRecipientsField = shouldShowRecipientsField()
    val user = LocalUser.current
    val shouldShowEmailAddressField = user.isGuest() || showRecipientsField
    AnimatedVisibility(visible = shouldShowEmailAddressField, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(textFieldSpacing)) {
            val isAuthorError = checkEmailError(isAuthor = true)
            val isRecipientError = checkEmailError(isAuthor = false)

            SwissTransferTextField(
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.transferSenderAddressPlaceholder),
                initialValue = transferAuthorEmail.value,
                keyboardType = KeyboardType.Email,
                maxLineNumber = 1,
                imeAction = ImeAction.Next,
                isError = isAuthorError,
                isReadOnly = LocalUser.current.hasAccount(),
                supportingText = getEmailError(isAuthorError),
                onValueChange = { transferAuthorEmail.value = it },
            )

            AnimatedVisibility(
                visible = user.hasAccount() || showRecipientsField // If user has an account, animated with parent.
            ) {
                EmailAddressTextField(
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.transferRecipientAddressPlaceholder),
                    initialValue = recipientEmail.get(),
                    validatedRecipientsEmails = validatedRecipientsEmails,
                    onValueChange = { recipientEmail.set(it.text) },
                    isError = isRecipientError,
                    supportingText = getEmailError(isRecipientError),
                    trailingIcon = {
                        TrailingButton(
                            appIcon = AppIcons.PersonsCircleAdd,
                            onClick = { launchPickContactSafely(pickContactLauncher) },
                            contentDescriptionRes = R.string.contentDescriptionButtonSelectContact
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun TrailingButton(appIcon: ImageVector, onClick: () -> Unit, @StringRes contentDescriptionRes: Int) {
    IconButton(onClick = onClick) {
        Icon(appIcon, stringResource(contentDescriptionRes), Modifier.size(Dimens.SmallIconSize))
    }
}

@Composable
private fun getEmailError(isError: Boolean): @Composable (() -> Unit)? {
    val supportingText: @Composable (() -> Unit)? = if (isError) {
        { Text(stringResource(R.string.invalidAddress)) }
    } else {
        null
    }

    return supportingText
}

@Composable
private fun SendByOptions(selectedTransferType: GetSetCallbacks<TransferTypeUi>, modifier: Modifier = Modifier) {
    PickFilesTitle(R.string.transferTypeTitle, modifier)
    TransferTypeButtons(HORIZONTAL_PADDING, selectedTransferType)
}

@Composable
private fun TransferOptions(
    transferOptionsCallbacks: TransferOptionsCallbacks,
    organizationSwitcherBottomSheet: @Composable (closeBottomSheet: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {

    var showTransferOption by rememberSaveable { mutableStateOf<TransferOptionType?>(null) }

    fun closeTransferOption() {
        showTransferOption = null
    }

    Column(modifier = modifier) {
        PickFilesTitle(R.string.advancedSettingsTitle)
        TransferOptionsTypes(
            transferOptionsStates = transferOptionsCallbacks.transferOptionsStates,
            onClick = { selectedOptionType -> showTransferOption = selectedOptionType },
        )
        TransferOptionsDialogs(
            { showTransferOption },
            transferOptionsCallbacks,
            organizationSwitcherBottomSheet,
            ::closeTransferOption,
        )
    }
}

@Composable
private fun TransferOptionsDialogs(
    selectedOptionType: () -> TransferOptionType?,
    transferOptionsCallbacks: TransferOptionsCallbacks,
    organizationSwitcherBottomSheet: @Composable (closeBottomSheet: () -> Unit) -> Unit,
    closeTransferOption: () -> Unit,
) {
    when (selectedOptionType()) {
        TransferOptionType.SEND_WITH -> organizationSwitcherBottomSheet(closeTransferOption)
        TransferOptionType.VALIDITY_DURATION -> ValidityPeriodBottomSheet(
            onOptionClicked = { transferOptionsCallbacks.onTransferOptionValueSelected(it) },
            closeBottomSheet = closeTransferOption,
            initialValue = transferOptionsCallbacks.settingStateOf(TransferOptionType.VALIDITY_DURATION),
        )
        TransferOptionType.DOWNLOAD_NUMBER_LIMIT -> DownloadLimitBottomSheet(
            onOptionClicked = { transferOptionsCallbacks.onTransferOptionValueSelected(it) },
            closeBottomSheet = closeTransferOption,
            initialValue = transferOptionsCallbacks.settingStateOf(TransferOptionType.DOWNLOAD_NUMBER_LIMIT),
        )
        TransferOptionType.PASSWORD -> PasswordOptionAlertDialog(
            password = transferOptionsCallbacks.password,
            onConfirmation = { passwordOption ->
                transferOptionsCallbacks.onTransferOptionValueSelected(passwordOption)
                closeTransferOption()
            },
            closeAlertDialog = closeTransferOption,
            isPasswordValid = transferOptionsCallbacks.isPasswordValid,
        )
        TransferOptionType.LANGUAGE -> EmailLanguageBottomSheet(
            onOptionClicked = { transferOptionsCallbacks.onTransferOptionValueSelected(it) },
            closeBottomSheet = closeTransferOption,
            initialValue = transferOptionsCallbacks.settingStateOf(TransferOptionType.LANGUAGE),
        )
        null -> Unit
    }
}

private fun TransferOptionsCallbacks.settingStateOf(transferOptionType: TransferOptionType): SettingOption? {
    return transferOptionsStates().firstOrNull { it.transferOptionType == transferOptionType }?.settingState?.invoke()
}

@Composable
private fun PickFilesTitle(@StringRes titleRes: Int, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier.padding(vertical = Margin.Medium),
        style = SwissTransferTheme.typography.bodySmallRegular,
        text = stringResource(titleRes),
    )
}

@Composable
private fun SendButton(
    canSendStatus: () -> CanSendStatus,
    expectsClick: () -> Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LargeButton(
        modifier = modifier,
        title = stringResource(R.string.transferSendButton),
        style = ButtonType.Primary,
        showIndeterminateProgress = { canSendStatus().hasIssue(CanSendStatus.Issue.Files.Processing) },
        enabled = expectsClick,
        onClick = onClick,
    )
}

data class EmailTextFieldCallbacks(
    val transferAuthorEmail: MutableState<String>,
    val isAuthorEmailInvalid: () -> Boolean,
    val recipientEmail: GetSetCallbacks<String>,
    val isRecipientEmailInvalid: () -> Boolean,
    val validatedRecipientsEmails: GetSetCallbacks<Set<String>>
) {

    fun checkEmailError(isAuthor: Boolean): Boolean {
        return if (isAuthor) {
            isAuthorEmailInvalid() && transferAuthorEmail.value.isNotEmpty()
        } else {
            isRecipientEmailInvalid() && recipientEmail.get().isNotEmpty()
        }
    }
}

data class TransferOptionsCallbacks(
    val transferOptionsStates: () -> List<TransferOptionState>,
    val onTransferOptionValueSelected: (SettingOption) -> Unit,
    val password: GetSetCallbacks<String>,
    val isPasswordValid: () -> Boolean,
)

data class TransferOptionState(
    val transferOptionType: TransferOptionType,
    val settingState: () -> SettingOption?,
)

private fun transferOptionState(
    transferOptionType: TransferOptionType,
    isDisplayed: Boolean = true,
    settingState: () -> SettingOption?,
): TransferOptionState? = if (isDisplayed) TransferOptionState(transferOptionType, settingState) else null

data class OrganizationTransferOption(val organization: OrganizationAccount) : SettingOption {
    override val title: @Composable () -> String = { organization.name }
    override val imageVector: ImageVector? = null
    override val imageVectorResId: Int? = null
}

enum class PasswordTransferOption(
    override val title: @Composable () -> String,
    override val imageVector: ImageVector? = null,
    override val imageVectorResId: Int? = null,
) : SettingOption {
    NONE({ stringResource(R.string.settingsOptionNone) }),
    ACTIVATED({ stringResource(R.string.settingsOptionActivated) }),
}

@PreviewAllWindows
@Composable
private fun Preview(@PreviewParameter(UserListPreviewParameterProvider::class) users: List<User>) {
    val files = filesPreviewData
    val transferOptionsCallbacks = TransferOptionsCallbacks(
        transferOptionsStates = {
            listOf(
                TransferOptionState(
                    transferOptionType = TransferOptionType.VALIDITY_DURATION,
                    settingState = { ValidityPeriodOption.THIRTY },
                ),
                TransferOptionState(
                    transferOptionType = TransferOptionType.DOWNLOAD_NUMBER_LIMIT,
                    settingState = { DownloadLimitOption.TWO_HUNDRED_FIFTY },
                ),
                TransferOptionState(
                    transferOptionType = TransferOptionType.PASSWORD,
                    settingState = { PasswordTransferOption.NONE },
                ),
                TransferOptionState(
                    transferOptionType = TransferOptionType.LANGUAGE,
                    settingState = { EmailLanguageOption.FRENCH },
                ),
            )
        },
        onTransferOptionValueSelected = {},
        password = GetSetCallbacks(get = { "password" }, set = {}),
        isPasswordValid = { true },
    )

    val emailTextFieldCallbacks = EmailTextFieldCallbacks(
        transferAuthorEmail = remember { mutableStateOf("") },
        isAuthorEmailInvalid = { false },
        recipientEmail = GetSetCallbacks(get = { "test.test@ik me" }, set = {}),
        isRecipientEmailInvalid = { true },
        validatedRecipientsEmails = GetSetCallbacks(get = { setOf("test.test@ik.me") }, set = {}),
    )

    CompositionLocalProvider(LocalUser provides users.first()) {
        SwissTransferTheme {
            PickFilesScreen(
                files = { files },
                canSendStatus = { CanSendStatus.Yes },
                onTransferTitleChange = {},
                emailTextFieldCallbacks = emailTextFieldCallbacks,
                transferMessageCallbacks = GetSetCallbacks(get = { "" }, set = {}),
                selectedTransferType = GetSetCallbacks(get = { TransferTypeUi.Mail }, set = {}),
                transferOptionsCallbacks = transferOptionsCallbacks,
                pickFiles = {},
                selectContact = {},
                exitNewTransfer = {},
                onSendButtonClick = {},
                isAwaitingSend = { true },
                navigateToFilesDetails = {},
                snackbarHostState = remember { SnackbarHostState() }
            )
        }
    }
}
