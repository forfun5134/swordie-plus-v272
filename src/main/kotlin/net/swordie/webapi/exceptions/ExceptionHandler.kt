package net.swordie.webapi.exceptions

import jakarta.ws.rs.BadRequestException
import jakarta.ws.rs.ClientErrorException
import jakarta.ws.rs.ForbiddenException
import jakarta.ws.rs.NotFoundException
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import jakarta.ws.rs.ext.ExceptionMapper
import jakarta.ws.rs.ext.Provider
import net.swordie.webapi.protocol.result.ErrorResult
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

/** Turns anything a route throws into a JSON body: 5xx are logged and hidden, other statuses keep their message. */
@Provider
class ExceptionHandler : ExceptionMapper<Exception> {

    override fun toResponse(e: Exception): Response {
        val status = getStatusByExceptionType(e)
        val message: String?
        if (status == Response.Status.INTERNAL_SERVER_ERROR) {
            log.error("ExceptionHandler.toResponse", e)
            message = "Server error."
        } else {
            log.warn("[ExceptionHandler]: Non-500 error: " + e.message)
            message = e.message
        }
        return Response
            .status(status)
            .entity(ErrorResult(message))
            .type(MediaType.APPLICATION_JSON)
            .build()
    }

    private fun getStatusByExceptionType(e: Exception): Response.Status {
        if (e is BadRequestException) {
            return Response.Status.BAD_REQUEST
        }

        if (e is ForbiddenException) {
            return Response.Status.FORBIDDEN
        }

        if (e is NotFoundException) {
            return Response.Status.NOT_FOUND
        }

        if (e is ClientErrorException) {
            // other 4xx errors thrown on purpose (e.g. 409 Conflict) keep their status and message
            val status = Response.Status.fromStatusCode(e.response.status)
            return status ?: Response.Status.BAD_REQUEST
        }

        return Response.Status.INTERNAL_SERVER_ERROR
    }

    companion object {
        private val log: Logger = LogManager.getLogger()
    }
}
