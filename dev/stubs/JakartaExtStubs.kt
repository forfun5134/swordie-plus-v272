// Signature-only stand-in for jakarta.ws.rs.ext.
@file:Suppress("unused")

package jakarta.ws.rs.ext

interface ExceptionMapper<E : Throwable> {
    fun toResponse(e: E): jakarta.ws.rs.core.Response
}

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class Provider

/** A writer-side interceptor: the filters that add headers to an answer run here. */
interface WriterInterceptor {
    fun aroundWriteTo(writerInterceptorContext: WriterInterceptorContext)
}

interface WriterInterceptorContext {
    fun getHeaders(): jakarta.ws.rs.core.MultivaluedMap<String, Any>

    fun proceed()
}
