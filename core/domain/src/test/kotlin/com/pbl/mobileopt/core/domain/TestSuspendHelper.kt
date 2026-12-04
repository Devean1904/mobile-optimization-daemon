package com.pbl.mobileopt.core.domain

import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

/**
 * Minimal pure-stdlib helper to invoke suspend functions synchronously in JVM unit tests
 * without adding extra dependencies to :core:domain.
 */
fun runBlockingTest(block: suspend () -> Unit) {
    var error: Throwable? = null
    block.startCoroutine(
        object : Continuation<Unit> {
            override val context = EmptyCoroutineContext

            override fun resumeWith(result: Result<Unit>) {
                error = result.exceptionOrNull()
            }
        },
    )
    error?.let { throw it }
}
