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

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class ElementCollection

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class CollectionTable(val name: String = "", val joinColumns: Array<JoinColumn> = [])

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY, AnnotationTarget.PROPERTY_GETTER, AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class JoinColumn(val name: String = "", val referencedColumnName: String = "")

// The relation annotations EntityField reads; only their shapes matter to the type check.
enum class CascadeType { ALL, PERSIST, MERGE, REMOVE, REFRESH, DETACH }

enum class FetchType { LAZY, EAGER }

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class OneToOne(
    val cascade: Array<CascadeType> = [],
    val fetch: FetchType = FetchType.EAGER,
    val mappedBy: String = "",
    val orphanRemoval: Boolean = false,
)

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class OneToMany(
    val cascade: Array<CascadeType> = [],
    val fetch: FetchType = FetchType.LAZY,
    val mappedBy: String = "",
    val orphanRemoval: Boolean = false,
)

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class ManyToOne(
    val cascade: Array<CascadeType> = [],
    val fetch: FetchType = FetchType.EAGER,
)

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class ManyToMany(
    val cascade: Array<CascadeType> = [],
    val fetch: FetchType = FetchType.LAZY,
    val mappedBy: String = "",
)

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class JoinTable(
    val name: String = "",
    val joinColumns: Array<JoinColumn> = [],
    val inverseJoinColumns: Array<JoinColumn> = [],
)

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class MapKeyColumn(
    val name: String = "",
    val unique: Boolean = false,
    val nullable: Boolean = true,
)
