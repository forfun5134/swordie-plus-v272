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

// Method and path annotations: what a route class declares, for the type check only.
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class Path(val value: String = "")

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class GET

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class POST

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class PUT

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class DELETE

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class Produces(vararg val value: jakarta.ws.rs.core.MediaType)

@Target(AnnotationTarget.VALUE_PARAMETER, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class QueryParam(val value: String)

@Target(AnnotationTarget.VALUE_PARAMETER, AnnotationTarget.FUNCTION, AnnotationTarget.FIELD)
@Retention(AnnotationRetention.RUNTIME)
annotation class HeaderParam(val value: String)

@Target(AnnotationTarget.VALUE_PARAMETER, AnnotationTarget.FUNCTION, AnnotationTarget.FIELD)
@Retention(AnnotationRetention.RUNTIME)
annotation class PathParam(val value: String)

@Target(AnnotationTarget.VALUE_PARAMETER, AnnotationTarget.FUNCTION, AnnotationTarget.FIELD)
@Retention(AnnotationRetention.RUNTIME)
annotation class FormParam(val value: String)

@Target(AnnotationTarget.VALUE_PARAMETER, AnnotationTarget.FUNCTION, AnnotationTarget.FIELD)
@Retention(AnnotationRetention.RUNTIME)
annotation class CookieParam(val value: String)

@Target(AnnotationTarget.FIELD, AnnotationTarget.VALUE_PARAMETER, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class DefaultValue(val value: String)

@Target(AnnotationTarget.VALUE_PARAMETER, AnnotationTarget.FIELD, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class Context
