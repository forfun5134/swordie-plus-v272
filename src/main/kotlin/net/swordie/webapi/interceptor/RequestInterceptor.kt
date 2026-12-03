package net.swordie.webapi.interceptor

import jakarta.ws.rs.WebApplicationException
import jakarta.ws.rs.ext.Provider
import jakarta.ws.rs.ext.WriterInterceptor
import jakarta.ws.rs.ext.WriterInterceptorContext
import net.swordie.ms.ServerConstants
import java.io.IOException

/** Adds the permissive CORS headers, and the noindex tag when this server asks search engines to stay out. */
@Provider
class RequestInterceptor : WriterInterceptor {

    @Throws(IOException::class, WebApplicationException::class)
    override fun aroundWriteTo(writerInterceptorContext: WriterInterceptorContext) {
        val headers = writerInterceptorContext.getHeaders()

        headers.putSingle("Access-Control-Allow-Origin", "*")
        headers.putSingle("Access-Control-Allow-Methods", "*")
        headers.putSingle("Access-Control-Allow-Headers", "*")
        if (ServerConstants.WEB_NO_SEARCH_ENGINES) {
            headers.putSingle("X-Robots-Tag", "noindex, nofollow")
        }

        writerInterceptorContext.proceed()
    }
}
