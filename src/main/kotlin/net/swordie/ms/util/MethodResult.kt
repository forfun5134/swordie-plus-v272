package net.swordie.ms.util

/**
 * The outcome of an operation that either produces a value or fails with a message.
 *
 * Kotlin code returns `Result<T>` with [success] or [failure] instead; the unnamed type here is what the existing
 * call sites use (`isSuccess()`, `getResult()`, `getErrorMessage()`).
 *
 * A [success] result never has an error message and a [failure] never has a value, so the main constructors take one
 * or the other; the two-argument [of] is for the code that builds a failure around a partial value.
 */
class MethodResult<T> private constructor(
    val result: T?,
    val isSuccess: Boolean,
    val errorMessage: String?,
) {

    constructor(result: T) : this(result, true, null)

    constructor(errorMessage: String) : this(null, false, errorMessage)

    /** A result with both a value and the message [errorMessage]; [isSuccess] says which one counts. */
    companion object {
        @JvmStatic
        fun <T> success(result: T): MethodResult<T> = MethodResult(result)

        @JvmStatic
        fun <T> failure(errorMessage: String): MethodResult<T> = MethodResult(errorMessage)

        @JvmStatic
        fun <T> of(result: T?, errorMessage: String?): MethodResult<T> =
            MethodResult(result, errorMessage == null, errorMessage)
    }
}
