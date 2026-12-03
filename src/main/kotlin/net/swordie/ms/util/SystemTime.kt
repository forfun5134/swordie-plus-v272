package net.swordie.ms.util

import javax.persistence.Column
import javax.persistence.Entity
import javax.persistence.GeneratedValue
import javax.persistence.GenerationType
import javax.persistence.Id
import javax.persistence.Table

/**
 * The year and month the server last rolled over to (`systemtimes` table): the monthly reset bookkeeping.
 *
 * `id` is a `@JvmField` (nothing collides); `year`/`month` stay properties, because a `@JvmField year` would be a
 * field that a subclass of `AnnotatedElement` (the enum/annotation bases) declares as `getYear()`. The ORM reads entity
 * state through the bean accessors (`getYear()`, `getMonth()`), so it sees the same names either way. The class keeps
 * the no-arg constructor the ORM needs.
 */
@Entity
@Table(name = "systemtimes")
class SystemTime() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JvmField
    var id: Int = 0

    // not @JvmField: `year` would clash with the java.lang.reflect.AnnotatedElement.getYear(), and the ORM reads entity
    // state through the bean accessors anyway
    @Column(name = "yr")
    var year: Int = 0

    @Column(name = "mnth")
    var month: Int = 0

    constructor(year: Int, month: Int) : this() {
        this.year = year
        this.month = month
    }
}
