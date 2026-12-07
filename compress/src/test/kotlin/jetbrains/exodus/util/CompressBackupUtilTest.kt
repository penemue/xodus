/**
 * Copyright 2022 - 2026 Vyacheslav Lukianov
 * Copyright 2010 - 2022 JetBrains s.r.o.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package jetbrains.exodus.util

import org.apache.commons.compress.archivers.ArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.junit.After
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.zip.GZIPInputStream

private val RANDOM = Random(System.currentTimeMillis())

class CompressBackupUtilTest {

    private lateinit var randName: String
    private lateinit var dest: File

    @Before
    fun setUp() {
        val classesDir = checkNotNull(javaClass.classLoader.getResource(".")).file
        randName = classesDir + RANDOM.nextLong()
        dest = File("$randName.tar.gz")
    }

    @After
    fun tearDown() {
        if (!dest.delete()) {
            dest.deleteOnExit()
        }
    }

    @Test
    fun testNoSource() {
        Assert.assertThrows(IllegalArgumentException::class.java) {
            CompressBackupUtil.tar(File("$randName.txt"), dest)
        }
    }

    @Test
    fun testDestExists() {
        dest.createNewFile()
        Assert.assertThrows(IllegalArgumentException::class.java) {
            CompressBackupUtil.tar(File("$randName.txt"), dest)
        }
    }

    @Test
    fun testFileArchived() {
        val src = File("$randName.txt")
        src.writeText("12345")
        CompressBackupUtil.tar(src, dest)
        Assert.assertTrue("No destination archive created", dest.exists())
        val entries = readEntries(1)
        Assert.assertEquals("Entry has wrong size", 5L, entries[0].size)
    }

    @Test
    fun testFolderArchived() {
        val src = File(randName)
        src.mkdir()
        File(src, "1.txt").writeText("12345")
        File(src, "2.txt").writeText("12")
        CompressBackupUtil.tar(src, dest)
        Assert.assertTrue("No destination archive created", dest.exists())
        val [entry1, entry2] = readEntries(2).sortedBy { it.name }
        Assert.assertEquals("Entry has wrong size", 5L, entry1.size)
        Assert.assertEquals("Entry has wrong relative path", "${src.name}/1.txt", entry1.name)
        Assert.assertEquals("Entry has wrong size", 2L, entry2.size)
        Assert.assertEquals("Entry has wrong relative path", "${src.name}/2.txt", entry2.name)
    }

    private fun readEntries(count: Int): List<ArchiveEntry> =
        TarArchiveInputStream(GZIPInputStream(dest.inputStream().buffered())).use { tar ->
            List(count) {
                checkNotNull(tar.nextEntry) { "No entry found in destination archive" }
            }
        }
}
