package com.rama.teyin.managers

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileSortTest {

    @get:Rule
    val temp = TemporaryFolder()

    private fun entry(name: String, isDirectory: Boolean = false, bytes: Int = 0, modified: Long = 0L): FsNode {
        val file = if (isDirectory) temp.newFolder(name) else temp.newFile(name).apply {
            writeBytes(ByteArray(bytes))
            setLastModified(modified)
        }
        if (isDirectory) file.setLastModified(modified)
        return FileNode(file, isDirectory)
    }

    private fun names(entries: List<FsNode>) = entries.map { it.name }

    @Test
    fun nameSortsDirectoriesFirstThenCaseInsensitiveName() {
        val entries = listOf(
            entry("beta.txt"),
            entry("Alpha"),
            entry("zeta", isDirectory = true),
            entry("dir", isDirectory = true)
        )

        assertEquals(
            listOf("dir", "zeta", "Alpha", "beta.txt"),
            names(sortEntries(entries, FileSort.NAME))
        )
    }

    @Test
    fun modifiedSortsNewestFirstWithNameTieBreak() {
        val entries = listOf(
            entry("old.txt", modified = 1_000L),
            entry("new.txt", modified = 3_000L),
            entry("same-b.txt", modified = 2_000L),
            entry("same-a.txt", modified = 2_000L)
        )

        assertEquals(
            listOf("new.txt", "same-a.txt", "same-b.txt", "old.txt"),
            names(sortEntries(entries, FileSort.MODIFIED))
        )
    }

    @Test
    fun sizeSortsLargestFirstAndDirectoriesByName() {
        val entries = listOf(
            entry("small.txt", bytes = 1),
            entry("large.txt", bytes = 10),
            entry("zdir", isDirectory = true),
            entry("adir", isDirectory = true)
        )

        assertEquals(
            listOf("adir", "zdir", "large.txt", "small.txt"),
            names(sortEntries(entries, FileSort.SIZE))
        )
    }

    @Test
    fun typeSortsByExtensionThenName() {
        val entries = listOf(
            entry("b.txt"),
            entry("a.txt"),
            entry("c.log"),
            entry("noext")
        )

        assertEquals(
            listOf("noext", "c.log", "a.txt", "b.txt"),
            names(sortEntries(entries, FileSort.TYPE))
        )
    }

    @Test
    fun zeroMetadataFallsBackToName() {
        val entries = listOf(
            entry("b.txt"),
            entry("a.txt"),
            entry("dir", isDirectory = true)
        )

        assertEquals(
            listOf("dir", "a.txt", "b.txt"),
            names(sortEntries(entries, FileSort.MODIFIED))
        )
        assertEquals(
            listOf("dir", "a.txt", "b.txt"),
            names(sortEntries(entries, FileSort.SIZE))
        )
    }

    @Test
    fun storedValueFallsBackToName() {
        assertEquals(FileSort.SIZE, FileSort.fromStoredValue("SIZE"))
        assertEquals(FileSort.NAME, FileSort.fromStoredValue(null))
        assertEquals(FileSort.NAME, FileSort.fromStoredValue("unknown"))
    }
}
