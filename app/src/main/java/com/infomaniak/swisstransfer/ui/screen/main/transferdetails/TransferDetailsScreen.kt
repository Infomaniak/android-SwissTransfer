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
package com.infomaniak.swisstransfer.ui.screen.main.transferdetails

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateSet
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.infomaniak.core.common.utils.FORMAT_DATE_FULL
import com.infomaniak.core.common.utils.format
import com.infomaniak.core.permissionmanager.PermissionManagerState
import com.infomaniak.core.permissionmanager.PermissionType
import com.infomaniak.core.permissionmanager.rememberPermissionManagerState
import com.infomaniak.core.ui.compose.margin.Margin
import com.infomaniak.core.ui.compose.preview.PreviewAllWindows
import com.infomaniak.multiplatform_swisstransfer.common.ext.toDateFromSeconds
import com.infomaniak.multiplatform_swisstransfer.common.interfaces.ui.FileUi
import com.infomaniak.multiplatform_swisstransfer.common.interfaces.ui.TransferUi
import com.infomaniak.multiplatform_swisstransfer.common.matomo.MatomoName
import com.infomaniak.multiplatform_swisstransfer.common.models.TransferDirection
import com.infomaniak.swisstransfer.R
import com.infomaniak.swisstransfer.ui.MatomoSwissTransfer
import com.infomaniak.swisstransfer.ui.components.ButtonType
import com.infomaniak.swisstransfer.ui.components.EmailsFlowRow
import com.infomaniak.swisstransfer.ui.components.FileItemList
import com.infomaniak.swisstransfer.ui.components.SwissTransferCard
import com.infomaniak.swisstransfer.ui.components.SwissTransferTopAppBar
import com.infomaniak.swisstransfer.ui.components.TopAppBarButtons
import com.infomaniak.swisstransfer.ui.components.TransferFilesSelectionTopAppBar
import com.infomaniak.swisstransfer.ui.images.AppImages.AppIcons
import com.infomaniak.swisstransfer.ui.images.icons.ArrowDownBar
import com.infomaniak.swisstransfer.ui.images.icons.LockedTextField
import com.infomaniak.swisstransfer.ui.images.icons.QrCode
import com.infomaniak.swisstransfer.ui.images.icons.Share
import com.infomaniak.swisstransfer.ui.navigation.MainNavigation.TransferIdType
import com.infomaniak.swisstransfer.ui.previewparameter.TransferUiListPreviewParameter
import com.infomaniak.swisstransfer.ui.screen.main.components.SwissTransferScaffold
import com.infomaniak.swisstransfer.ui.screen.main.transferdetails.TransferDetailsViewModel.DeletableFromHistory
import com.infomaniak.swisstransfer.ui.screen.main.transferdetails.TransferDetailsViewModel.TransferDetailsUiState.Loading
import com.infomaniak.swisstransfer.ui.screen.main.transferdetails.TransferDetailsViewModel.TransferDetailsUiState.Success
import com.infomaniak.swisstransfer.ui.screen.main.transferdetails.TransferDetailsViewModel.TransferDetailsUiState.TransferError
import com.infomaniak.swisstransfer.ui.screen.main.transferdetails.components.PasswordBottomSheet
import com.infomaniak.swisstransfer.ui.screen.main.transferdetails.components.QrCodeBottomSheet
import com.infomaniak.swisstransfer.ui.screen.main.transferdetails.components.TransferInfo
import com.infomaniak.swisstransfer.ui.screen.main.transferdetails.emptystate.EmptyStateScreen
import com.infomaniak.swisstransfer.ui.screen.newtransfer.pickfiles.components.DeeplinkPasswordAlertDialog
import com.infomaniak.swisstransfer.ui.theme.SwissTransferTheme
import com.infomaniak.swisstransfer.ui.utils.isWindowSmall
import com.infomaniak.swisstransfer.ui.utils.openFile
import com.infomaniak.swisstransfer.ui.utils.shareText
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun TransferDetailsScreen(
    transferIdType: TransferIdType,
    direction: TransferDirection,
    navigateBack: (() -> Unit)?,
    navigateToFolder: (folderUuid: String) -> Unit,
    onDeleteTransfer: () -> Unit,
    transferDetailsViewModel: TransferDetailsViewModel = hiltViewModel<TransferDetailsViewModel>(),
) {
    val uiState by transferDetailsViewModel.uiState.collectAsStateWithLifecycle()
    val isDeeplinkPasswordNeeded by transferDetailsViewModel.isDeeplinkNeedingPassword.collectAsStateWithLifecycle()
    val isWrongDeeplinkPassword by transferDetailsViewModel.isWrongDeeplinkPassword.collectAsStateWithLifecycle()

    LaunchedEffect(transferIdType) {
        transferDetailsViewModel.loadTransfer(transferIdType)
    }

    val context = LocalContext.current
    when (val state = uiState) {
        Loading -> {
            SwissTransferScaffold(topBar = { SwissTransferTopAppBar(title = "") }) {}
        }
        is Success -> {
            val success by rememberUpdatedState(state)
            TransferDetailsScreen(
                transferUrl = transferDetailsViewModel.getTransferUrl(state.transfer),
                direction = direction,
                navigateBack = navigateBack,
                getTransfer = { success.transfer },
                runDownloadUi = { ui, transfer, downloadTarget ->
                    transferDetailsViewModel.handleTransferDownload(
                        ui = ui,
                        transfer = transfer,
                        downloadTarget = downloadTarget,
                        openFile = { uri -> context.openFile(uri) },
                        direction = direction,
                    )
                },
                previewUriForFile = { transfer, file -> transferDetailsViewModel.previewUriForFile(transfer, file) },
                checkedFiles = transferDetailsViewModel.checkedFiles,
                clearCheckedFiles = { transferDetailsViewModel.checkedFiles.clear() },
                setFileCheckStatus = { fileUid, isChecked ->
                    if (isChecked) transferDetailsViewModel.checkedFiles.add(fileUid)
                    else transferDetailsViewModel.checkedFiles.remove(fileUid)
                },
                navigateToFolder = navigateToFolder,
                onDownloadSelection = { selectedUids ->
                    transferDetailsViewModel.triggerFilesSelectionDownload(selectedUids, direction)
                }
            )
        }
        is TransferError -> {
            EmptyStateScreen(
                transferError = state,
                onCloseClicked = if (isWindowSmall()) {
                    { navigateBack?.invoke() }
                } else {
                    null
                },
                onDeleteTransferClicked = { transferError ->
                    transferDetailsViewModel.deleteTransfer(transferIdType)
                    matomoTrackDeleteTransfer(transferError)
                    onDeleteTransfer()
                }
            )
        }
    }

    if (isDeeplinkPasswordNeeded) {
        DeeplinkPasswordAlertDialog(
            password = transferDetailsViewModel.deeplinkPassword,
            closeAlertDialog = {
                transferDetailsViewModel.resetIsDeeplinkNeedingPassword()
                navigateBack?.invoke()
            },
            onConfirmation = { transferDetailsViewModel.loadTransfer(transferIdType) },
            isError = { isWrongDeeplinkPassword },
        )
    }
}

private fun matomoTrackDeleteTransfer(state: DeletableFromHistory) {
    MatomoSwissTransfer.trackDeleteTransferHistory(
        when (state) {
            is TransferError.Expired.Deleted -> MatomoName.ExpiredDate
            is TransferError.Expired.ByDate -> MatomoName.ExpiredDate
            is TransferError.Expired.ByQuota -> MatomoName.ExpiredDownloads
            is TransferError.VirusDetected -> MatomoName.VirusDetected
        }
    )
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun TransferDetailsScreen(
    transferUrl: String,
    direction: TransferDirection,
    navigateBack: (() -> Unit)?,
    getTransfer: () -> TransferUi,
    runDownloadUi: suspend (ui: TransferDownloadUi, transfer: TransferUi, downloadTarget: DownloadTarget) -> Nothing,
    checkedFiles: SnapshotStateSet<String>,
    clearCheckedFiles: () -> Unit,
    setFileCheckStatus: (String, Boolean) -> Unit,
    navigateToFolder: (folderUuid: String) -> Unit,
    previewUriForFile: (transfer: TransferUi, file: FileUi) -> Flow<Uri?> = { _, _ -> emptyFlow() },
    onDownloadSelection: (Set<String>) -> Unit = {},
) {
    val transferRecipients: Set<String> = getTransfer().recipientsEmails
    val transferUuid = getTransfer().uuid

    var isMultiselectOn: Boolean by rememberSaveable(transferUuid) { mutableStateOf(false) }
    LaunchedEffect(transferUuid) {
        clearCheckedFiles()
        isMultiselectOn = false
    }

    var showQrCodeBottomSheet: Boolean by rememberSaveable { mutableStateOf(false) }
    var showPasswordBottomSheet: Boolean by rememberSaveable { mutableStateOf(false) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val snackbarHostState = remember { SnackbarHostState() }
    val downloadUi = remember(lifecycle) {
        TransferDownloadComposeUi(lifecycle, snackbarHostState, direction)
    }
    val transferFlow = remember { snapshotFlow { getTransfer() } }
    LaunchedEffect(Unit) {
        transferFlow.collectLatest { transfer ->
            val target = when (val singleFile = transfer.files.singleOrNull()) {
                null -> DownloadTarget.EntireTransfer
                else -> DownloadTarget.SingleFile(singleFile)
            }
            runDownloadUi(downloadUi, transfer, target)
        }
    }

    val writeExternalStoragePermissionManager = rememberPermissionManagerState(PermissionType.WriteExternalStorage)

    SwissTransferScaffold(
        topBar = {
            TransferDetailsScreenTopAppBar(
                isMultiselectOn = isMultiselectOn,
                checkedFiles = checkedFiles,
                direction = direction,
                downloadUi = downloadUi,
                callbacks = TransferDetailsScreenTopAppBarCallbacks(
                    getTransfer = getTransfer,
                    setMultiselect = { isMultiselectOn = it },
                    clearCheckedFiles = clearCheckedFiles,
                    setFileCheckStatus = setFileCheckStatus,
                    navigateBack = navigateBack,
                    showQrCodeBottomSheet = { showQrCodeBottomSheet = true },
                ),
            )
        },
        snackbarHost = {
            // Modifier.navigationBarsPadding() wouldn't work here, but this does.
            SnackbarHost(snackbarHostState, Modifier.padding(getBottomBarPadding()))
        },
    ) {
        Column {

            FilesList(
                snackbarHostState = snackbarHostState,
                getTransfer = getTransfer,
                transferRecipients = transferRecipients,
                isMultiselectOn = isMultiselectOn,
                checkedFiles = checkedFiles,
                setFileCheckStatus = { fileUid, isChecked ->
                    if (!isChecked && checkedFiles.size <= 1) {
                        isMultiselectOn = false
                        clearCheckedFiles()
                    } else {
                        setFileCheckStatus(fileUid, isChecked)
                    }
                },
                navigateToFolder = navigateToFolder,
                transferFlow = transferFlow,
                runDownloadUi = runDownloadUi,
                previewUriForFile = previewUriForFile,
                direction = direction,
                onLongClick = { uid ->
                    if (!isMultiselectOn) {
                        isMultiselectOn = true
                        clearCheckedFiles()
                        setFileCheckStatus(uid, true)
                    }
                }
            )

            TransferDetailsScreenBottomBar(
                isMultiselectOn = isMultiselectOn,
                checkedFiles = checkedFiles,
                writeExternalStoragePermissionManager = writeExternalStoragePermissionManager,
                direction = direction,
                transferUrl = transferUrl,
                downloadUi = downloadUi,
                callbacks = TransferDetailsScreenBottomBarCallbacks(
                    getTransfer = getTransfer,
                    setMultiselect = { isMultiselectOn = it },
                    onDownloadSelection = onDownloadSelection,
                    clearCheckedFiles = clearCheckedFiles,
                    showQrCodeBottomSheet = { showQrCodeBottomSheet = true },
                    showPasswordBottomSheet = { showPasswordBottomSheet = true },
                ),
            )
        }

        QrCodeBottomSheet(
            isVisible = { showQrCodeBottomSheet },
            transferUrl = transferUrl,
            closeBottomSheet = { showQrCodeBottomSheet = false },
        )
        PasswordBottomSheet(
            isVisible = { showPasswordBottomSheet },
            transferPassword = { getTransfer().password },
            closeBottomSheet = { showPasswordBottomSheet = false },
            onShowPassword = { MatomoSwissTransfer.trackTransferEvent(direction, MatomoName.ShowPassword) },
            onCopyPassword = { MatomoSwissTransfer.trackTransferEvent(direction, MatomoName.CopyPassword) },
        )
    }
}

@Composable
private fun TransferDetailsScreenTopAppBar(
    isMultiselectOn: Boolean,
    checkedFiles: SnapshotStateSet<String>,
    direction: TransferDirection,
    downloadUi: TransferDownloadComposeUi,
    callbacks: TransferDetailsScreenTopAppBarCallbacks,
) {
    val selectedCount by remember { derivedStateOf { checkedFiles.count() } }

    if (isMultiselectOn) {
        TransferFilesSelectionTopAppBar(
            selectedCount = selectedCount,
            filesCount = callbacks.getTransfer().files.size,
            onToggleSelection = toggleSelection(
                callbacks.clearCheckedFiles,
                callbacks.getTransfer,
                checkedFiles,
                callbacks.setFileCheckStatus
            ),
            onCancelSelection = {
                callbacks.setMultiselect(false)
                callbacks.clearCheckedFiles()
            },
        )
    } else {
        val title = callbacks.getTransfer().title ?: callbacks.getTransfer().createdDateTimestamp.toDateFromSeconds()
            .format(FORMAT_DATE_FULL)
        SwissTransferTopAppBar(
            title = title,
            navigationIcon = {
                if (isWindowSmall()) {
                    TopAppBarButtons.Back(onClick = callbacks.navigateBack ?: {})
                }
            },
            actions = {
                when (direction) {
                    TransferDirection.SENT -> downloadUi.TopAppBarButton()
                    TransferDirection.RECEIVED -> TopAppBarButtons.QrCode {
                        MatomoSwissTransfer.trackReceivedTransferEvent(MatomoName.ShowQRCode)
                        callbacks.showQrCodeBottomSheet()
                    }
                }
            },
        )
    }
}

private fun toggleSelection(
    clearCheckedFiles: () -> Unit,
    getTransfer: () -> TransferUi,
    checkedFiles: SnapshotStateSet<String>,
    setFileCheckStatus: (String, Boolean) -> Unit
): (Boolean) -> Unit = { selectAll ->
    if (!selectAll) {
        clearCheckedFiles()
    } else {
        val allFiles = getTransfer().files
        if (checkedFiles.size == allFiles.size) {
            clearCheckedFiles()
        } else {
            allFiles.forEach { file ->
                setFileCheckStatus(file.uid, true)
            }
        }
    }
}

@Composable
private fun TransferDetailsScreenBottomBar(
    isMultiselectOn: Boolean,
    checkedFiles: SnapshotStateSet<String>,
    writeExternalStoragePermissionManager: PermissionManagerState,
    direction: TransferDirection,
    transferUrl: String,
    downloadUi: TransferDownloadComposeUi,
    callbacks: TransferDetailsScreenBottomBarCallbacks,
) {
    BottomBar(getBottomBarPadding()) {
        val context = LocalContext.current
        val buttonsModifier = Modifier.weight(1f)
        if (isMultiselectOn) {
            val selectedUids = checkedFiles.toSet()

            BottomBarButton(
                icon = AppIcons.ArrowDownBar,
                labelResId = R.string.buttonDownloadSelected,
                enabled = selectedUids.isNotEmpty(),
                onClick = writeExternalStoragePermissionManager.dropIfDenied {
                    callbacks.onDownloadSelection(selectedUids)
                    callbacks.clearCheckedFiles()
                    callbacks.setMultiselect(false)
                },
                modifier = buttonsModifier,
            )
        } else {
            BottomBarButton(
                icon = AppIcons.Share,
                labelResId = R.string.buttonShare,
                onClick = {
                    MatomoSwissTransfer.trackTransferEvent(direction, MatomoName.Share)
                    context.shareText(transferUrl)
                },
                modifier = buttonsModifier,
            )

            when (direction) {
                TransferDirection.SENT -> {
                    BottomBarButton(
                        icon = AppIcons.QrCode,
                        labelResId = R.string.transferTypeQrCode,
                        onClick = {
                            MatomoSwissTransfer.trackSentTransferEvent(MatomoName.ShowQRCode)
                            callbacks.showQrCodeBottomSheet()
                        },
                        modifier = buttonsModifier,
                    )

                    val shouldShowPassword = callbacks.getTransfer().password?.isNotEmpty() == true
                    if (shouldShowPassword) {
                        BottomBarButton(
                            icon = AppIcons.LockedTextField,
                            labelResId = R.string.settingsOptionPassword,
                            onClick = {
                                callbacks.showPasswordBottomSheet()
                            },
                            modifier = buttonsModifier,
                        )
                    }
                }
                TransferDirection.RECEIVED -> downloadUi.BottomBarItem(modifier = buttonsModifier)
            }
        }
    }
}

@Composable
fun getBottomBarPadding(): PaddingValues {
    return if (isWindowSmall()) {
        WindowInsets.navigationBars.asPaddingValues()
    } else {
        PaddingValues()
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun ColumnScope.FilesList(
    snackbarHostState: SnackbarHostState,
    getTransfer: () -> TransferUi,
    transferRecipients: Set<String>,
    isMultiselectOn: Boolean,
    checkedFiles: SnapshotStateSet<String>,
    setFileCheckStatus: (String, Boolean) -> Unit,
    transferFlow: Flow<TransferUi>,
    direction: TransferDirection,
    runDownloadUi: suspend (ui: TransferDownloadUi, transfer: TransferUi, downloadTarget: DownloadTarget) -> Nothing,
    navigateToFolder: ((folderUuid: String) -> Unit)? = null,
    previewUriForFile: (transfer: TransferUi, file: FileUi) -> Flow<Uri?> = { _, _ -> emptyFlow() },
    onLongClick: ((String) -> Unit)? = null,
) {

    val shouldDisplayRecipients = transferRecipients.isNotEmpty()
    val shouldDisplayMessage = getTransfer().message.isNullOrBlank().not()

    FileItemList(
        modifier = Modifier
            .weight(1.0f)
            .padding(horizontal = Margin.Medium),
        snackbarHostState = snackbarHostState,
        files = getTransfer().files,
        isNewTransfer = false,
        isRemoveButtonVisible = false,
        isCheckboxVisible = { isMultiselectOn },
        isUidChecked = { fileUid -> fileUid in checkedFiles },
        setUidCheckStatus = { fileUid, isChecked -> setFileCheckStatus(fileUid, isChecked) },
        navigateToFolder = { fileUuid ->
            navigateToFolder?.invoke(fileUuid)
        },
        header = {
            Column {
                Spacer(Modifier.height(Margin.Large))
                TransferInfo(getTransfer)
                Spacer(Modifier.height(Margin.Large))
                if (shouldDisplayRecipients) TransferRecipients(transferRecipients)
                if (shouldDisplayRecipients && shouldDisplayMessage) Spacer(Modifier.height(Margin.Mini))
                if (shouldDisplayMessage) TransferMessage(getTransfer().message!!)
                if (shouldDisplayRecipients || shouldDisplayMessage) Spacer(Modifier.height(Margin.Large))
                TransferContentHeader()
            }
        },
        transferFlow = transferFlow,
        runDownloadUi = runDownloadUi,
        previewUriForFile = previewUriForFile,
        direction = direction,
        onLongClick = onLongClick,
    )
}

@Composable
private fun TransferRecipients(recipients: Set<String>) {
    Column {
        Text(
            text = pluralStringResource(R.plurals.recipientHeader, recipients.count()),
            style = SwissTransferTheme.typography.bodySmallRegular,
            color = SwissTransferTheme.colors.secondaryTextColor,
        )
        Spacer(Modifier.height(Margin.Mini))
        EmailsFlowRow(recipients.toList())
    }
}

@Composable
private fun TransferMessage(transferMessage: String) {
    Column {
        Text(
            text = stringResource(R.string.messageHeader),
            style = SwissTransferTheme.typography.bodySmallRegular,
            color = SwissTransferTheme.colors.secondaryTextColor,
        )
        Spacer(Modifier.height(Margin.Medium))
        SwissTransferCard {
            Text(
                text = transferMessage,
                style = SwissTransferTheme.typography.bodySmallRegular,
                color = SwissTransferTheme.colors.primaryTextColor,
                modifier = Modifier.padding(all = Margin.Large),
            )
        }
    }
}

@Composable
private fun TransferContentHeader() {
    Text(
        text = stringResource(R.string.transferContentHeader),
        style = SwissTransferTheme.typography.bodySmallRegular,
        color = SwissTransferTheme.colors.secondaryTextColor,
    )
}

@Composable
fun BottomBar(paddingValues: PaddingValues, modifier: Modifier = Modifier, content: @Composable (RowScope.() -> Unit)) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SwissTransferTheme.colors.navigationItemBackground)
            .wrapContentHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalDivider()
        Row(
            modifier = Modifier
                .padding(horizontal = Margin.Micro)
                .heightIn(min = 80.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
        Spacer(Modifier.height(paddingValues.calculateBottomPadding()))
    }
}

@Composable
fun BottomBarButton(
    icon: ImageVector,
    labelResId: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    extraBackgroundContent: @Composable BoxScope.() -> Unit = {}
) = Button(
    colors = ButtonType.Tertiary.buttonColors(),
    enabled = enabled,
    onClick = { onClick() },
    modifier = modifier,
) {
    Column(
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            extraBackgroundContent()
            Icon(icon, null)
        }
        Spacer(Modifier.height(Margin.Micro))
        Text(text = stringResource(labelResId), textAlign = TextAlign.Center)
    }
}

@PreviewAllWindows
@Composable
private fun Preview(@PreviewParameter(TransferUiListPreviewParameter::class) transfers: List<TransferUi>) {
    SwissTransferTheme {
        Surface {
            TransferDetailsScreen(
                transferUrl = "",
                direction = TransferDirection.SENT,
                navigateBack = null,
                getTransfer = { transfers.first() },
                runDownloadUi = { _, _, _ -> awaitCancellation() },
                checkedFiles = remember { mutableStateSetOf() },
                clearCheckedFiles = {},
                setFileCheckStatus = { _, _ -> },
                navigateToFolder = { _ -> },
            )
        }
    }
}

private data class TransferDetailsScreenTopAppBarCallbacks(
    val getTransfer: () -> TransferUi,
    val setMultiselect: (Boolean) -> Unit,
    val clearCheckedFiles: () -> Unit,
    val setFileCheckStatus: (String, Boolean) -> Unit,
    val showQrCodeBottomSheet: () -> Unit,
    val navigateBack: (() -> Unit)?,
)

private data class TransferDetailsScreenBottomBarCallbacks(
    val getTransfer: () -> TransferUi,
    val setMultiselect: (Boolean) -> Unit,
    val clearCheckedFiles: () -> Unit,
    val showQrCodeBottomSheet: () -> Unit,
    val showPasswordBottomSheet: () -> Unit,
    val onDownloadSelection: (Set<String>) -> Unit,
)
