/*
 * Infomaniak SwissTransfer - Android
 * Copyright (C) 2024 Infomaniak Network SA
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
package com.infomaniak.swisstransfer

import com.infomaniak.multiplatform_swisstransfer.common.interfaces.transfers.Transfer
import com.infomaniak.multiplatform_swisstransfer.common.interfaces.ui.FileUi
import com.infomaniak.multiplatform_swisstransfer.common.interfaces.ui.TransferUi
import com.infomaniak.swisstransfer.dataset.DummyTransfer
import com.infomaniak.swisstransfer.ui.utils.ExpiryStatus
import com.infomaniak.swisstransfer.ui.utils.daysBeforeExpiry
import com.infomaniak.swisstransfer.ui.utils.expiryStatus
import com.infomaniak.swisstransfer.ui.utils.isExpired
import org.junit.Test

class TransferDatesUnitTest {

    @Test
    fun check_expiryStatus_are_correct() {
        assert(DummyTransfer.expired.toUi().expiryStatus() == ExpiryStatus.EXPIRED)
        assert(DummyTransfer.expiresToday.toUi().expiryStatus() == ExpiryStatus.EXPIRES_TODAY)
        assert(DummyTransfer.expiresTomorrow.toUi().expiryStatus() == ExpiryStatus.EXPIRES_TOMORROW)
        assert(DummyTransfer.notExpired.toUi().expiryStatus() == ExpiryStatus.NOT_EXPIRED)
    }

    @Test
    fun check_daysBeforeExpiry_are_correct() {
        assert(DummyTransfer.expired.toUi().daysBeforeExpiry == -5)
        assert(DummyTransfer.expiresToday.toUi().daysBeforeExpiry == 0)
        assert(DummyTransfer.expiresTomorrow.toUi().daysBeforeExpiry == 1)
        assert(DummyTransfer.notExpired.toUi().daysBeforeExpiry == 5)
    }

    @Test
    fun check_isExpired_are_correct() {
        assert(DummyTransfer.expired.toUi().isExpired)
        assert(DummyTransfer.expiresToday.toUi().isExpired.not())
        assert(DummyTransfer.expiresTomorrow.toUi().isExpired.not())
        assert(DummyTransfer.notExpired.toUi().isExpired.not())
        assert(DummyTransfer.downloaded.toUi().isExpired)
    }

    // `TransferUi(Transfer)` was a V1-only secondary constructor removed in multiplatform-SwissTransfer 13.x.
    private fun Transfer.toUi() = TransferUi(
        uuid = linkUUID,
        linkId = null,
        createdDateTimestamp = createdDateTimestamp,
        expirationDateTimestamp = expiredDateTimestamp,
        sizeUploaded = container?.sizeUploaded ?: 0,
        downloadLimit = container?.downloadLimit ?: 0,
        downloadLeft = downloadCounterCredit,
        title = null,
        message = container?.message,
        password = password,
        recipientsEmails = recipientsEmails,
        files = container?.files?.map(::FileUi) ?: emptyList(),
        direction = transferDirection,
        transferStatus = transferStatus,
    )
}
