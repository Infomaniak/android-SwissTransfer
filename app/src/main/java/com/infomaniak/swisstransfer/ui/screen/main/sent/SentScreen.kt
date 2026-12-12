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
package com.infomaniak.swisstransfer.ui.screen.main.sent

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infomaniak.core.ui.compose.preview.PreviewAllWindows
import com.infomaniak.multiplatform_swisstransfer.common.matomo.MatomoCategory
import com.infomaniak.multiplatform_swisstransfer.common.matomo.MatomoScreen
import com.infomaniak.swisstransfer.R
import com.infomaniak.swisstransfer.ui.MatomoSwissTransfer
import com.infomaniak.swisstransfer.ui.components.BrandTopAppBar
import com.infomaniak.swisstransfer.ui.components.NewTransferFab
import com.infomaniak.swisstransfer.ui.components.NewTransferFabType
import com.infomaniak.swisstransfer.ui.components.OrganizationSwitcher
import com.infomaniak.swisstransfer.ui.components.OrganizationSwitcherViewModel
import com.infomaniak.swisstransfer.ui.components.SwissTransferTopAppBar
import com.infomaniak.swisstransfer.ui.components.transfer.TransferItemList
import com.infomaniak.swisstransfer.ui.components.transfer.TransferListHeader
import com.infomaniak.swisstransfer.ui.navigation.MainNavigation.TransferIdType
import com.infomaniak.swisstransfer.ui.previewparameter.GroupedTransfersPreviewParameterProvider
import com.infomaniak.swisstransfer.ui.screen.main.components.SwissTransferScaffold
import com.infomaniak.swisstransfer.ui.screen.main.transfers.GroupedTransfers
import com.infomaniak.swisstransfer.ui.screen.main.transfers.TransfersViewModel
import com.infomaniak.swisstransfer.ui.screen.main.transfers.TransfersViewModel.TransferUiState
import com.infomaniak.swisstransfer.ui.theme.LocalWindowAdaptiveInfo
import com.infomaniak.swisstransfer.ui.theme.SwissTransferTheme
import com.infomaniak.swisstransfer.ui.utils.isWindowLarge
import com.infomaniak.swisstransfer.ui.utils.isWindowSmall

@Composable
fun SentScreen(
    navigateToDetails: (transferIdType: TransferIdType) -> Unit,
    getSelectedTransferIdType: () -> TransferIdType?,
    hasTransfer: (Boolean) -> Unit,
    onDeleteTransfer: () -> Unit,
    transfersViewModel: TransfersViewModel = hiltViewModel<TransfersViewModel>(),
    organizationSwitcherViewModel: OrganizationSwitcherViewModel = hiltViewModel<OrganizationSwitcherViewModel>(),
) {

    val uiState by transfersViewModel.sentTransfersUiState.collectAsStateWithLifecycle()
    val accountTransfersAreEmpty by transfersViewModel.accountTransfersAreEmpty.collectAsStateWithLifecycle()
    val organizations by organizationSwitcherViewModel.organizations.collectAsStateWithLifecycle()

    hasTransfer((uiState as? TransferUiState.Success)?.data?.isNotEmpty() == true)

    LaunchedEffect(Unit) { MatomoSwissTransfer.trackScreen(MatomoScreen.Sent) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        transfersViewModel.fetchPendingTransfers()
    }

    SentScreen(
        uiState = { uiState },
        navigateToDetails = navigateToDetails,
        getSelectedTransferIdType = getSelectedTransferIdType,
        onDeleteTransfer = { transferUuid ->
            transfersViewModel.deleteTransfer(transferUuid)
            onDeleteTransfer()
        },
        shouldShowHeaderWhenEmpty = { organizations.size > 1 && !accountTransfersAreEmpty },
    )
}

@Composable
private fun SentScreen(
    uiState: () -> TransferUiState,
    navigateToDetails: (transferIdType: TransferIdType) -> Unit,
    getSelectedTransferIdType: () -> TransferIdType?,
    onDeleteTransfer: (String) -> Unit,
    shouldShowHeaderWhenEmpty: () -> Boolean = { false },
    organizationSwitcher: @Composable () -> Unit = { OrganizationSwitcher() },
) {
    val windowAdaptiveInfo = LocalWindowAdaptiveInfo.current

    SwissTransferScaffold(
        topBar = {
            if (windowAdaptiveInfo.isWindowLarge()) {
                SwissTransferTopAppBar(title = stringResource(R.string.sentFilesTitle))
            } else {
                BrandTopAppBar()
            }
        },
        floatingActionButton = {
            val hasTransfers = (uiState() as? TransferUiState.Success)?.data?.isNotEmpty() == true
            if (isWindowSmall() && hasTransfers) {
                NewTransferFab(
                    newTransferFabType = NewTransferFabType.BOTTOM_BAR,
                    matomoCategory = MatomoCategory.ImportFileFromSent,
                )
            }
        },
    ) {
        (uiState() as? TransferUiState.Success)?.let { transferUiStateSuccess ->
            TransferItemList(
                modifier = Modifier.fillMaxHeight(),
                navigateToDetails = navigateToDetails,
                getSelectedTransferIdType = getSelectedTransferIdType,
                onDeleteTransfer = onDeleteTransfer,
                getTransfers = { transferUiStateSuccess.data },
                header = TransferListHeader(
                    title = stringResource(R.string.sentFilesTitle),
                    belowTitle = organizationSwitcher,
                    showWhenEmpty = shouldShowHeaderWhenEmpty,
                ),
                emptyState = { SentEmptyScreen() },
            )
        }
    }
}

@PreviewAllWindows
@Composable
private fun Preview(@PreviewParameter(GroupedTransfersPreviewParameterProvider::class) transfers: GroupedTransfers) {
    SwissTransferTheme {
        Surface {
            SentScreen(
                uiState = { TransferUiState.Success(transfers) },
                navigateToDetails = {},
                getSelectedTransferIdType = { null },
                onDeleteTransfer = {},
                organizationSwitcher = {},
            )
        }
    }
}
