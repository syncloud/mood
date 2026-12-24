package org.syncloud.mood.engine.failure

object Failures {

    fun message(error: Throwable): String = error.message ?: error.javaClass.simpleName

    fun chain(error: Throwable): Sequence<Throwable> = generateSequence(error) { it.cause }

    fun wrap(prefix: String, error: Throwable): Exception = IllegalStateException("$prefix: ${message(error)}", error)
}
