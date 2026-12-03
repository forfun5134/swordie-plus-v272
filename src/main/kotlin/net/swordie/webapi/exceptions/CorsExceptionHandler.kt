package net.swordie.webapi.exceptions

import jakarta.ws.rs.core.Response
import jakarta.ws.rs.ext.ExceptionMapper
import org.jboss.resteasy.spi.DefaultOptionsMethodException

/** Answers a CORS preflight with 200 and the permissive headers, instead of the 405 RESTEasy would send. */
class CorsExceptionHandler : ExceptionMapper<DefaultOptionsMethodException> {

    override fun toResponse(e: DefaultOptionsMethodException): Response {
        // Hacky, but meh
        return Response.status(200)
            .header("Access-Control-Allow-Origin", "*")
            .header("Access-Control-Allow-Methods", "*")
            .header("Access-Control-Allow-Headers", "*").build()
    }
}
