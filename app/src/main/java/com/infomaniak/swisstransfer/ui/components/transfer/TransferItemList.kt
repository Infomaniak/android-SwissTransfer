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
package com.infomaniak.swisstransfer.ui.components.transfer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.infomaniak.core.sentry.SentryLog
import com.infomaniak.core.ui.compose.margin.Margin
import com.infomaniak.core.ui.compose.preview.PreviewLightAndDark
import com.infomaniak.swisstransfer.R
import com.infomaniak.swisstransfer.ui.components.SmallOrMediumWindowScreenTitle
import com.infomaniak.swisstransfer.ui.components.SwipeToDismissComponent
import com.infomaniak.swisstransfer.ui.navigation.MainNavigation.TransferLinkId
import com.infomaniak.swisstransfer.ui.previewparameter.GroupedTransfersPreviewParameterProvider
import com.infomaniak.swisstransfer.ui.screen.main.transfers.GroupedTransfers
import com.infomaniak.swisstransfer.ui.theme.CustomShapes
import com.infomaniak.swisstransfer.ui.theme.SwissTransferTheme

data class TransferListHeader(
    val title: String,
    val belowTitle: @Composable () -> Unit = {},
    val showWhenEmpty: () -> Boolean = { false },
)

private const val TAG = "TransferItemList"

@Composable
fun TransferItemList(
    header: TransferListHeader,
    navigateToDetails: (linkId: TransferLinkId) -> Unit,
    getSelectedLinkId: () -> TransferLinkId?,
    getTransfers: () -> GroupedTransfers,
    onDeleteTransfer: (String) -> Unit,
    emptyState: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val movableEmptyState = remember(emptyState) { movableContentOf { emptyState() } }
    val headerContent = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(Margin.Mini)) {
            SmallOrMediumWindowScreenTitle(title = header.title)
            header.belowTitle()
        }
    }

    AnimatedContent(
        targetState = getTransfers().isEmpty(),
        transitionSpec = { fadeIn() togetherWith fadeOut() },
    ) { isEmpty ->
        if (isEmpty) {
            if (header.showWhenEmpty()) {
                Column(modifier = Modifier.fillMaxHeight()) {
                    Box(modifier = Modifier.padding(horizontal = Margin.Medium, vertical = Margin.Large)) { headerContent() }
                    Box(modifier = Modifier.weight(1.0f)) { movableEmptyState() }
                }
            } else {
                movableEmptyState()
            }
        } else {
            TransferItemList(
                header = headerContent,
                navigateToDetails = navigateToDetails,
                getSelectedLinkId = getSelectedLinkId,
                onDeleteTransfer = onDeleteTransfer,
                modifier = modifier,
                getTransfers = getTransfers,
            )
        }
    }
}

@Composable
private fun TransferItemList(
    header: @Composable () -> Unit,
    navigateToDetails: (TransferLinkId) -> Unit,
    getSelectedLinkId: () -> TransferLinkId?,
    getTransfers: () -> GroupedTransfers,
    onDeleteTransfer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedLinkId = getSelectedLinkId()
    val itemShape = CustomShapes.SMALL
    // stickyHeader seems to over-remember, causing theme to not be applied.
    // Hoisting it outside of the LazyColumn fixes it.
    val stickyHeaderBackground = SwissTransferTheme.materialColors.background

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Margin.Mini),
        contentPadding = PaddingValues(top = Margin.Large, bottom = Margin.Medium, start = Margin.Medium, end = Margin.Medium),
    ) {

        item { header() }

        getTransfers().forEach { (section, transfers) ->
            stickyHeader(key = section.uid) {
                Box(
                    modifier = Modifier
                        .fillParentMaxWidth()
                        .background(stickyHeaderBackground)
                        .animateItem()
                ) {
                    // Needed for section.title below, because the context stays the same on configuration changes.
                    // Reading this makes sure composition happens.
                    LocalConfiguration.current

                    Text(
                        section.title(LocalContext.current),
                        style = SwissTransferTheme.typography.bodySmallRegular,
                        color = SwissTransferTheme.colors.secondaryTextColor,
                        modifier = Modifier.padding(vertical = Margin.Mini)
                    )
                }
            }

            items(
                count = transfers.count(),
                key = { transfers[it].uuid },
                contentType = { transfers[it] },
                itemContent = {
                    val transfer = transfers[it]
                    SwipeToDismissComponent(
                        modifier = Modifier.animateItem(),
                        contentShape = itemShape,
                        onSwiped = { onDeleteTransfer(transfer.uuid) },
                    ) {
                        TransferItem(
                            transfer = transfer,
                            shape = itemShape,
                            isSelected = { selectedLinkId != null && selectedLinkId.value == transfer.linkId },
                            onClick = {
                                val linkId = transfer.linkId
                                if (linkId == null) {
                                    SentryLog.wtf(TAG, "The transfer is missing a linkId") { scope ->
                                        scope.extras["transferUuid"] = transfer.uuid
                                    }
                                } else {
                                    navigateToDetails(TransferLinkId(linkId))
                                }
                            },
                        )
                    }
                },
            )
        }
    }
}

@PreviewLightAndDark
@Composable
private fun Preview(@PreviewParameter(GroupedTransfersPreviewParameterProvider::class) transfers: GroupedTransfers) {
    SwissTransferTheme {
        Surface {
            TransferItemList(
                header = TransferListHeader(title = stringResource(R.string.sentFilesTitle)),
                navigateToDetails = {},
                getSelectedLinkId = { null },
                getTransfers = { transfers },
                onDeleteTransfer = {},
                emptyState = {},
            )
        }
    }
}
