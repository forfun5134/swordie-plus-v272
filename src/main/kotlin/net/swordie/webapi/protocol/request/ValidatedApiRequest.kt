package net.swordie.webapi.protocol.request

/** A request body that checks itself before the route body runs; [validate] throws on a bad one. */
abstract class ValidatedApiRequest {

    abstract fun validate()
}
