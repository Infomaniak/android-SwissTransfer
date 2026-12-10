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
package com.infomaniak.swisstransfer.dataset

import com.infomaniak.core.common.utils.endOfTheDay
import com.infomaniak.core.common.utils.startOfTheDay
import com.infomaniak.core.common.utils.tomorrow
import com.infomaniak.multiplatform_swisstransfer.common.ext.toDateFromSeconds
import com.infomaniak.multiplatform_swisstransfer.common.interfaces.ui.FileUi
import com.infomaniak.multiplatform_swisstransfer.common.interfaces.ui.TransferUi
import com.infomaniak.multiplatform_swisstransfer.common.models.TransferStatus
import com.infomaniak.multiplatform_swisstransfer.common.utils.DateUtils.SECONDS_IN_A_DAY
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

object DummyTransfer {

    @OptIn(ExperimentalTime::class)
    private val nowSeconds get() = Clock.System.now().epochSeconds
    private val nowDate = nowSeconds.toDateFromSeconds()

    private val transfer1 = TransferUi(
        uuid = "transfer1",
        linkId = "transferLinkId1",
        createdDateTimestamp = 0L,
        expirationDateTimestamp = nowSeconds - 5L * SECONDS_IN_A_DAY,
        sizeUploaded = 0L,
        downloadLimit = 20,
        downloadLeft = 12,
        title = null,
        message = null,
        password = null,
        files = listOf(
            createDummyFile(fileName = "cat no no.gif", mimeType = "image/gif"),
            createDummyFile(fileName = "cat vibe.gif", mimeType = "image/gif"),
        ),
        transferStatus = TransferStatus.READY,
    )

    private val transfer2 = transfer1.copy(
        uuid = "transfer2",
        linkId = "transferLinkId2",
        expirationDateTimestamp = nowDate.endOfTheDay().time / 1_000L,
        transferStatus = TransferStatus.WAIT_VIRUS_CHECK,
    )

    private val transfer3 = transfer2.copy(
        uuid = "transfer3",
        linkId = "transferLinkId3",
        expirationDateTimestamp = nowDate.tomorrow().startOfTheDay().time / 1_000L,
    )

    private val transfer4 = transfer2.copy(
        uuid = "transfer4",
        linkId = "transferLinkId4",
        expirationDateTimestamp = nowSeconds + 5L * SECONDS_IN_A_DAY,
    )

    private val transfer5 = transfer2.copy(
        uuid = "transfer5",
        linkId = "transferLinkId5",
        downloadLeft = 0,
        expirationDateTimestamp = nowSeconds + 10L * SECONDS_IN_A_DAY,
    )

    val expired: TransferUi = transfer1
    val expiresToday: TransferUi = transfer2
    val expiresTomorrow: TransferUi = transfer3
    val notExpired: TransferUi = transfer4
    val downloaded: TransferUi = transfer5

    val transfers = listOf(transfer1, transfer2, transfer3, transfer4, transfer5)

    private fun createDummyFile(fileName: String, mimeType: String? = null): FileUi = FileUi(
        uid = "$fileName|whatever",
        fileName = fileName,
        path = null,
        isFolder = false,
        fileSize = 10_000_000L,
        mimeType = mimeType,
        localPath = null,
        thumbnailPath = null,
    )
}
