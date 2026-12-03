// Signature-only stand-in for jakarta.ws.rs.container, for the CORS preflight filter.
@file:Suppress("unused")

package jakarta.ws.rs.container

import jakarta.ws.rs.core.Response

interface ContainerRequestFilter {
    fun filter(ctx: ContainerRequestContext)
}

abstract class ContainerRequestContext {
    abstract fun getMethod(): String

    abstract fun abortWith(response: Response)
}

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class PreMatching
