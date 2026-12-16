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
package com.infomaniak.swisstransfer.ui.utils

import androidx.activity.ComponentActivity
import com.infomaniak.multiplatform_swisstransfer.data.DeepLinkType

fun ComponentActivity.hasValidTransferDeeplink(): Boolean {
    val deeplink = intent?.data?.toString() ?: return false
    return when (DeepLinkType.fromURL(deeplink)) {
        is DeepLinkType.OpenTransfer, is DeepLinkType.DeleteTransfer -> true
        is DeepLinkType.ImportTransferFromExtension, null -> false
    }
}
