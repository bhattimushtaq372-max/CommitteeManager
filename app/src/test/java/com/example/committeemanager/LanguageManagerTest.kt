package com.example.committeemanager

import com.example.committeemanager.utils.LanguageManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageManagerTest {

    @Test
    fun `isRtlLanguage returns true for RTL locales and false for LTR locales`() {
        val rtlCodes = listOf("ur", "ar", "ps", "sd", "fa", "pa")
        val ltrCodes = listOf("en", "hi", "tr", "bn", "fr", "es")

        rtlCodes.forEach { code ->
            assertTrue("Expected $code to be RTL", LanguageManager.isRtlLanguage(code))
        }
        ltrCodes.forEach { code ->
            assertFalse("Expected $code to be LTR", LanguageManager.isRtlLanguage(code))
        }
    }
}
