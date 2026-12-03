package net.swordie.ms.ext

/**
 * An optional add-on loaded with [java.util.ServiceLoader] from
 * `META-INF/services/net.swordie.ms.ext.ServerExtension`. See [ServerHooks].
 *
 * It is an interface (not an abstract class) and its two methods have bodies, so a Java extension implements it with
 * only `install()`; `WebsiteExtension` is one.
 */
interface ServerExtension {

    /** Called early in startup, before the web API and the worlds start. Register hooks here. */
    fun install() {
    }

    /** Called once the server has finished loading. */
    fun onServerStarted() {
    }
}
