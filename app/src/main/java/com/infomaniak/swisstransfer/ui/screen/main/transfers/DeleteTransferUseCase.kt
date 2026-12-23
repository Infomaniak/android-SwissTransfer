/*
 * Infomaniak SwissTransfer - Android
 * Copyright (C) 2025 Infomaniak Network SA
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
package com.infomaniak.swisstransfer.ui.screen.main.transfers

import com.infomaniak.core.common.cancellable
import com.infomaniak.core.sentry.SentryLog
import com.infomaniak.multiplatform_swisstransfer.managers.TransferManager
import com.infomaniak.swisstransfer.di.IoDispatcher
import com.infomaniak.swisstransfer.ui.navigation.MainNavigation.TransferIdType
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

class DeleteTransferUseCase @Inject constructor(
    private val transferManager: TransferManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    operator fun invoke(transferUuid: String, coroutineScope: CoroutineScope) {
        coroutineScope.launch(ioDispatcher) {
            delete(transferUuid)
        }
    }

    suspend fun delete(transferIdType: TransferIdType) {
        val transferId = when (transferIdType) {
            is TransferIdType.TransferId -> transferIdType.value
            is TransferIdType.LinkId -> transferManager.getTransferByLinkId(transferIdType.value)?.uuid
        }
        if (transferId == null) {
            SentryLog.wtf(TAG, "The transferId cannot be null")
        } else {
            delete(transferId)
        }
    }

    private suspend fun delete(transferUuid: String) {
        runCatching {
            val organizationAccountId = transferManager.getTransferByUUID(transferUuid)?.organizationAccountId
            if (organizationAccountId == null) {
                SentryLog.wtf(TAG, "The transfer's organizationAccountId is missing, cannot delete it")
                return
            }
            transferManager.deleteTransfer(
                transferId = transferUuid,
                organizationAccountId = organizationAccountId,
            )
        }.cancellable().onFailure {
            SentryLog.e(TAG, "Failure for deleteTransfer", it)
        }
    }

    companion object {
        private val TAG = DeleteTransferUseCase::class.java.simpleName
    }
}
