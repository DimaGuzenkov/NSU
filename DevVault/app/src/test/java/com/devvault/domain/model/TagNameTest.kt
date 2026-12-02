package com.devvault.domain.model

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TagNameTest {
    @Test fun trimsAndNormalizesCase() {
        assertEquals("kotlin", normalizeTagName("  KoTLIN  "))
    }

    @Test fun rejectsBlankNames() {
        assertThrows(IllegalArgumentException::class.java) { normalizeTagName("  \t ") }
    }

    @Test fun normalizationDoesNotDependOnDeviceLocale() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale("tr", "TR"))
            assertEquals("i", normalizeTagName(" I "))
        } finally {
            Locale.setDefault(previous)
        }
    }
}
