package com.haji2027.core.common.parser

import com.haji2027.core.model.DoaItem
import kotlinx.serialization.json.Json
import java.io.InputStream

/**
 * Parser tangguh dan aman untuk memuat katalog doa haji dan umrah.
 */
object DoaCatalogParser {

    val jsonConfig = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        prettyPrint = false
    }

    /**
     * Mem-parsing string JSON menjadi [List] dari [DoaItem].
     */
    fun parseJson(jsonString: String): Result<List<DoaItem>> {
        return runCatching {
            jsonConfig.decodeFromString<List<DoaItem>>(jsonString)
        }
    }

    /**
     * Mem-parsing [InputStream] menjadi [List] dari [DoaItem].
     */
    fun parseJson(inputStream: InputStream): Result<List<DoaItem>> {
        return runCatching {
            val content = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            jsonConfig.decodeFromString<List<DoaItem>>(content)
        }
    }
}
