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
package com.infomaniak.swisstransfer.ui.screen.newtransfer

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ThumbnailsLocalStoragePathUnitTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun check_direct_children_are_resolved_inside_the_base_dir() {
        val baseDir = temporaryFolder.newFolder("thumbnails")
        val child = File(baseDir, "0f4b8b47-c452-475f-8551-4fa9bf33d370")

        assertEquals(child, resolveContainedChild(baseDir = baseDir, segment = child.name))
    }

    @Test
    fun check_traversal_attempts_are_rejected() {
        val baseDir = temporaryFolder.newFolder("thumbnails")

        assertNull(resolveContainedChild(baseDir = baseDir, segment = ".."))
        assertNull(resolveContainedChild(baseDir = baseDir, segment = "."))
        assertNull(resolveContainedChild(baseDir = baseDir, segment = ""))
        assertNull(resolveContainedChild(baseDir = baseDir, segment = " "))
        assertNull(resolveContainedChild(baseDir = baseDir, segment = "uuid/../databases"))
        assertNull(resolveContainedChild(baseDir = baseDir, segment = "uuid/databases"))
        assertNull(resolveContainedChild(baseDir = baseDir, segment = "..\\databases"))
    }

    @Test
    fun check_canonical_resolution_failures_are_rejected() {
        val baseDir = temporaryFolder.newFolder("thumbnails")

        assertNull(resolveContainedChild(baseDir = baseDir, segment = "invalid\u0000segment"))
    }
}
