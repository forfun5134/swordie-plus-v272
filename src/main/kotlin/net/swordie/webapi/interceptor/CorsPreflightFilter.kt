package net.swordie.webapi.interceptor

import jakarta.ws.rs.container.ContainerRequestContext
import jakarta.ws.rs.container.ContainerRequestFilter
import jakarta.ws.rs.container.PreMatching
import jakarta.ws.rs.core.Response
import jakarta.ws.rs.ext.Provider

/**
 * Answers a browser's CORS preflight (OPTIONS) right away. RESTEasy's own OPTIONS answer is plain text, which this
 * API has no writer for.
 */
@Provider
@PreMatching
class CorsPreflightFilter : ContainerRequestFilter {

    override fun filter(ctx: ContainerRequestContext) {
        if ("OPTIONS".equals(ctx.getMethod(), ignoreCase = true)) {
            ctx.abortWith(
                Response.noContent()
                    .header("Access-Control-Allow-Origin", "*")
                    .header("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS")
                    .header("Access-Control-Allow-Headers", "Authorization, Content-Type")
                    .header("Access-Control-Max-Age", "600")
                    .build()
            )
        }
    }
}
