package net.swordie.ms.util

/**
 * Marks a method the savers call to write one field of an entity (`@Saver(varName = "Name")`).
 *
 * An annotation, so it stays on the Java side of the boundary: the annotated methods are Java and so is the code that
 * reads the annotation.
 */
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FUNCTION)
annotation class Saver(val varName: String)
