package net.swordie.ms.jwzlib

/**
 * The node [WzObject.getChild] returns when the child is missing and the caller passed a default: a string-typed
 * property holding the default, so `getChild("name", "UNK").toString()` reads it. Callers also detect it
 * (`!(jobNode instanceof WzEmpty)`), so it stays a subclass rather than a plain [WzProperty].
 *
 * It is a [WzProperty] of `Any?`: the Java subclassed the raw type, and the default can be an int, a string or any
 * other object. The superclass argument also names `WzProperty.Type` in full: Kotlin does not inherit a Java-style
 * nested type into a subclass's scope.
 */
class WzEmpty<T> internal constructor(empty: String, defaultValue: T?) :
    WzProperty<Any?>(empty, null, WzProperty.Type.STRING) {

    init {
        setValue(defaultValue)
    }
}
