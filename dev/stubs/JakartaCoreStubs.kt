// Signature-only stand-in for jakarta.ws.rs.core and jakarta.ws.rs.ext.
@file:Suppress("unused")

package jakarta.ws.rs.core

enum class MediaType(val value: String) {
    APPLICATION_JSON("application/json"),
}

class Response {

    private val statusCode: Int = 0

    // Java's getStatus() is a getter, so Kotlin callers read it as `response.status`
    val status: Int get() = statusCode


    enum class Status(val statusCode: Int) {
        OK(200),
        NO_CONTENT(204),
        BAD_REQUEST(400),
        FORBIDDEN(403),
        NOT_FOUND(404),
        CONFLICT(409),
        TOO_MANY_REQUESTS(429),
        INTERNAL_SERVER_ERROR(500),
        SERVICE_UNAVAILABLE(503),
        ;

        companion object {
            @JvmStatic
            fun fromStatusCode(statusCode: Int): Status? = entries.firstOrNull { it.statusCode == statusCode }
        }
    }

    abstract class ResponseBuilder {
        abstract fun status(status: Status): ResponseBuilder
        abstract fun status(code: Int): ResponseBuilder
        abstract fun entity(entity: Any?): ResponseBuilder
        abstract fun header(name: String, value: Any?): ResponseBuilder
        abstract fun type(mediaType: MediaType): ResponseBuilder
        abstract fun build(): Response
    }

    companion object {
        @JvmStatic
        fun status(status: Status): ResponseBuilder = throw UnsupportedOperationException()

        @JvmStatic
        fun status(code: Int): ResponseBuilder = throw UnsupportedOperationException()

        @JvmStatic
        fun ok(): ResponseBuilder = throw UnsupportedOperationException()

        @JvmStatic
        fun noContent(): ResponseBuilder = throw UnsupportedOperationException()
    }
}

/** The headers of an answer or a request: the interceptor sets each of them with [putSingle]. */
interface MultivaluedMap<K, V> {
    fun putSingle(key: K, value: V)
    fun getFirst(key: K): V?
}
