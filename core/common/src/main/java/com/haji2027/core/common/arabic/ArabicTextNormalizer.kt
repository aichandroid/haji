package com.haji2027.core.common.arabic

/**
 * Utilitas normalisasi teks bahasa Arab untuk pencocokan transkripsi suara & kamus haji.
 * Menghapus harakat/tashkeel, menormalisasi ragam alif, ta marbutah, dan tanda baca.
 */
object ArabicTextNormalizer {

    // Karakter Tashkeel / Harakat (Fathah, Dammah, Kasrah, Tanwin, Sukun, Shaddah)
    private val TASHKEEL_REGEX = Regex("[\\u064B-\\u0652\\u0670\\u0640]")

    /**
     * Menghapus seluruh harakat/tashkeel dan tatweel dari teks Arab.
     */
    fun removeTashkeel(text: String): String {
        return text.replace(TASHKEEL_REGEX, "")
    }

    /**
     * Menormalisasi teks Arab:
     * - Menghapus harakat
     * - Menyatukan varian Alif (أ, إ, آ -> ا)
     * - Menyatukan Ta Marbutah ke Ha (ة -> ه)
     * - Menyatukan Alif Maqshurah ke Ya (ى -> ي)
     * - Menghapus tanda baca dan spasi berlebih
     */
    fun normalize(text: String): String {
        if (text.isBlank()) return ""

        var result = removeTashkeel(text.trim())

        // Normalisasi Alif
        result = result
            .replace('\u0622', '\u0627') // Alif with Madda -> Alif
            .replace('\u0623', '\u0627') // Alif with Hamza Above -> Alif
            .replace('\u0625', '\u0627') // Alif with Hamza Below -> Alif
            .replace('\u0671', '\u0627') // Alif Wasla -> Alif

        // Normalisasi Ta Marbutah ke Ha
        result = result.replace('\u0629', '\u0647')

        // Normalisasi Alif Maqshura ke Ya
        result = result.replace('\u0649', '\u064A')

        // Normalisasi spasi berulang
        result = result.replace(Regex("\\s+"), " ")

        return result.trim()
    }
}
