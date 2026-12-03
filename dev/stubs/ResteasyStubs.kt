// Signature-only stand-in for the one RESTEasy type the exception mappers name.
@file:Suppress("unused")

package org.jboss.resteasy.spi

open class DefaultOptionsMethodException(message: String?, cause: Throwable?) : RuntimeException(message, cause)
