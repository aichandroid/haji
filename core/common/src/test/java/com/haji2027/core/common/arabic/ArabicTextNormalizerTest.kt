package com.haji2027.core.common.arabic

import org.junit.Assert.assertEquals
import org.junit.Test

class ArabicTextNormalizerTest {

    @Test
    fun removeTashkeel_removesAllDiacritics() {
        val input = "طَرِيقُ الجَمَرَاتِ"
        val expected = "طريق الجمرات"
        assertEquals(expected, ArabicTextNormalizer.removeTashkeel(input))
    }

    @Test
    fun normalize_standardizesAlefAndTaMarbutah() {
        val input = "أَيْنَ الحَافِلَةُ؟"
        // Alif Hamzah -> Alif, Ta Marbutah -> Ha, Tashkeel removed
        val normalized = ArabicTextNormalizer.normalize(input)
        assertEquals("اين الحافله؟", normalized)
    }

    @Test
    fun normalize_handlesEmptyOrWhitespace() {
        assertEquals("", ArabicTextNormalizer.normalize("   "))
        assertEquals("", ArabicTextNormalizer.normalize(""))
    }
}
