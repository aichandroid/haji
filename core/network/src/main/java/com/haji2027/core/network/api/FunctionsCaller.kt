package com.haji2027.core.network.api

import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/**
 * Abstraksi eksekusi endpoint HTTPS Callable Cloud Functions.
 */
interface FunctionsCaller {
    suspend fun call(functionName: String, data: Map<String, Any?>): Result<Map<String, Any?>>
}

/**
 * Implementasi bawaan menggunakan Firebase Functions SDK.
 */
class DefaultFirebaseFunctionsCaller(
    functionsFactory: () -> FirebaseFunctions? = {
        try {
            FirebaseFunctions.getInstance()
        } catch (_: Throwable) {
            null
        }
    }
) : FunctionsCaller {

    private val functions: FirebaseFunctions? by lazy(functionsFactory)

    override suspend fun call(functionName: String, data: Map<String, Any?>): Result<Map<String, Any?>> = runCatching {
        val f = functions ?: throw IllegalStateException("Firebase Functions belum terkonfigurasi (Mode Offline)")
        val callable = f.getHttpsCallable(functionName).withTimeout(3, TimeUnit.SECONDS)
        val taskResult = callable.call(data).await()
        @Suppress("UNCHECKED_CAST")
        (taskResult.data as? Map<String, Any?>) ?: emptyMap()
    }
}
