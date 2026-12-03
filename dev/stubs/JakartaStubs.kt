// Signature-only stand-ins for jakarta.ws.rs, for type-checking the webapi packages.
//
// The real jar comes from Maven and is not reachable from this sandbox. Only what the ported packages touch is
// declared here: the exception types the validators throw, and just enough of Response/builder/Status to check the
// exception mappers. Nothing here is shipped; the real jar wins in the build.
@file:Suppress("unused")

package jakarta.ws.rs

import jakarta.ws.rs.core.Response

open class WebApplicationException(message: String?) : RuntimeException(message)

open class BadRequestException(message: String?) : WebApplicationException(message)

open class ClientErrorException(message: String?) : WebApplicationException(message) {
    // the real getResponse() is a Java getter, so Kotlin sees it as the property `response`
    val response: Response get() = Response()
}

open class ForbiddenException(message: String?) : ClientErrorException(message)

open class NotFoundException(message: String?) : ClientErrorException(message)
