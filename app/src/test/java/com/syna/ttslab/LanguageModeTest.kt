package com.syna.ttslab
import org.junit.Assert.assertEquals
import org.junit.Test
class LanguageModeTest {
    @Test fun englishCode() = assertEquals("en", LanguageMode.ENGLISH.code)
    @Test fun hindiCode() = assertEquals("hi", LanguageMode.HINDI.code)
    @Test fun hinglishIsExperimentalHindiMode() = assertEquals("hi", LanguageMode.HINGLISH.code)
}
