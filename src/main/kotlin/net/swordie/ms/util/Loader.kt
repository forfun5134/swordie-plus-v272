package net.swordie.ms.util

/**
 * Marks a method the `@Loader`-driven loaders call to read one field of a WZ node (`@Loader(varName = "Name")`).
 *
 * An annotation, so it stays on the Java side of the boundary: the annotated methods are Java (`EtcData`,
 * `ItemData`, `MonsterCollectionData`, `SkillData`) and the code that reads the annotation is Java too.
 */
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FUNCTION)
annotation class Loader(val varName: String)
