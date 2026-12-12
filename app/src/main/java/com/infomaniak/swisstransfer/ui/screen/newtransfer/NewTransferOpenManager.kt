package com.infomaniak.swisstransfer.ui.screen.newtransfer

import android.net.Uri
import com.infomaniak.multiplatform_swisstransfer.common.matomo.MatomoCategory
import kotlinx.coroutines.channels.Channel
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NewTransferOpenManager @Inject constructor() {
    sealed interface Reason {
        data class ExternalShareIncoming(val uris: List<Uri>) : Reason
        data class Other(val importOrigin: MatomoCategory? = null) : Reason
    }

    suspend fun readOpenReason(): Reason = reasonChannel.receive()

    fun setOpenReason(reason: Reason) {
        reasonChannel.trySend(reason)
    }

    private val reasonChannel = Channel<Reason>(capacity = 1)
}
