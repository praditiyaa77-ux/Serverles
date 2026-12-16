package com.emy.botserver

import com.emy.botserver.filemanager.SafeFs
import java.nio.file.Files
import org.junit.Assert.assertThrows
import org.junit.Test

class SafeFsTest {
    @Test fun rejectsTraversal() {
        val fs = SafeFs(Files.createTempDirectory("fs").toFile())
        assertThrows(IllegalArgumentException::class.java) { fs.resolve(fs.root, "../x") }
    }
}
