// Type-check stubs for the webapi packages: signature-only stand-ins for the jars this sandbox has no copy of.
package jakarta.ws.rs

open class WebApplicationException(message: String?) : RuntimeException(message)

open class BadRequestException(message: String?) : WebApplicationException(message)
