/*
 * Infomaniak SwissTransfer - Android
 * Copyright (C) 2026 Infomaniak Network SA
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

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeeplinkExtUnitTest {

    private fun isValid(deeplink: String): Boolean = TRANSFER_DEEPLINK_REGEX.matches(deeplink)

    @Test
    fun check_plain_transfer_deeplinks_are_accepted() {
        assertTrue(isValid("https://www.swisstransfer.com/d/0f4b8b47-c452-475f-8551-4fa9bf33d370"))
        assertTrue(isValid("https://www.swisstransfer.com/d/0f4b8b47-c452-475f-8551-4fa9bf33d370?delete=c73b47a5-0c5e-4334-9741-f3d414e6f22e"))
        assertTrue(isValid("https://swisstransfer.infomaniak.com/dl/0f4b8b47-c452-475f-8551-4fa9bf33d370"))
        assertTrue(isValid("https://swisstransfer-legacy.preprod.dev.infomaniak.ch/dl/link_id-1"))
    }

    @Test
    fun check_percent_encoded_separators_are_rejected() {
        assertFalse(isValid("https://swisstransfer.infomaniak.com/dl/linkId%2Ffiles%2FfileId%3Fredirect%3Dtrue"))
        assertFalse(isValid("https://www.swisstransfer.com/d/uuid%2F..%2F..%2Fdatabases%3Fredirect=true"))
    }

    @Test
    fun check_extra_segments_and_query_injection_are_rejected() {
        assertFalse(isValid("https://swisstransfer.infomaniak.com/dl/linkId/files/fileId"))
        assertFalse(isValid("https://swisstransfer.infomaniak.com/dl/linkId?redirect=true"))
        assertFalse(isValid("https://www.swisstransfer.com/d/uuid?delete=token&extra=param"))
        assertFalse(isValid("https://www.swisstransfer.com/dl/linkId/"))
    }

    @Test
    fun check_embedded_urls_are_rejected() {
        assertFalse(isValid("https://evil.com/?redirect=https://www.swisstransfer.com/d/uuid"))
    }
}
