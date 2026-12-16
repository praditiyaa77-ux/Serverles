package com.emy.botserver

import com.emy.botserver.core.Format
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test fun bytes() {
        assertEquals("512 B", Format.bytes(512))
        assertEquals("1.5 KB", Format.bytes(1536))
        assertEquals("150 MB", Format.bytes(150L * 1024 * 1024))
    }
    @Test fun duration() {
        assertEquals("30d", Format.duration(30_000))
        assertEquals("1m 30d", Format.duration(90_000))
        assertEquals("1j 1m", Format.duration(3_660_000))
        assertEquals("2h 3j", Format.duration(2L * 86400_000 + 3L * 3600_000))
    }
}
