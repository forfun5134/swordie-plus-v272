// Signature-only stand-in for the javax.persistence annotations the entity classes carry.
//
// The real build takes them from Maven; the sandbox has no javax.persistence jar, and the annotations are metadata that
// the ORM reads at runtime, so only their shapes matter for type checking.
package javax.persistence

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class Entity

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class Table(val name: String, val schema: String = "", val catalog: String = "")

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class Id

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class GeneratedValue(val strategy: GenerationType = GenerationType.AUTO, val generator: String = "")

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class Column(val name: String = "", val nullable: Boolean = true)

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY, AnnotationTarget.PROPERTY_GETTER, AnnotationTarget.PROPERTY_SETTER)
annotation class Transient

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class Convert(val converter: kotlin.reflect.KClass<*>)

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class Enumerated(val value: EnumType = EnumType.ORDINAL)

interface AttributeConverter<X, Y> {
    fun convertToDatabaseColumn(attribute: X?): Y?
    fun convertToEntityAttribute(dbData: Y?): X?
}

enum class GenerationType { TABLE, SEQUENCE, IDENTITY, AUTO }

enum class EnumType { ORDINAL, STRING }
