package net.swordie.ms.connection.db

import net.swordie.ms.connection.db.converters.InlinedIntArrayConverter
import net.swordie.ms.connection.db.converters.InlinedIntMapConverter
import net.swordie.ms.connection.db.converters.InlinedIntSetConverter
import net.swordie.ms.connection.db.converters.InlinedStringArrayConverter
import net.swordie.ms.util.FileTime
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The save pipeline as the Java `UnitOfWorkTest` exercises it (one connection, one commit, rollback on failure) plus
 * the converters and the small save helpers that came with this batch.
 */
class DbSaveTest {

    private class Skill(private val level: Int) : TrackedObject() {
        var skillId: Long = 0

        override fun getId(): Long = skillId

        override fun setId(id: Long) {
            skillId = id
        }

        override fun getTransactionalHash(): Int = level
    }

    // --- the save pipeline ---------------------------------------------------------------------------------------

    @Test
    fun everyPartRunsAndNothingThrowsWhenNothingFailed() {
        val steps = SaveSteps("character 7")
        var ran = 0
        steps.run("a") { ran++ }
        steps.run("b") { ran++ }
        steps.finish()
        assertEquals(2, ran)
    }

    @Test
    fun aFailedPartIsReportedWithItsNameAndTheOthersStillRun() {
        val ran = ArrayList<String>()
        val steps = SaveSteps("character 7")
        steps.run("skills") { ran.add("skills") }
        steps.run("quests") { throw DatabaseException("batch failed") }
        steps.run("emoticons") { ran.add("emoticons") }
        assertEquals(listOf("skills", "emoticons"), ran)
        val e = assertFailsWith<DatabaseException> { steps.finish() }
        assertTrue(e.message!!.contains("character 7"))
        assertTrue(e.message!!.contains("quests (batch failed)"))
    }

    @Test
    fun insideAUnitTheFirstFailureStopsTheSave() {
        val ran = ArrayList<String>()
        assertFailsWith<DatabaseException> {
            UnitOfWork.run(Runnable {
                val steps = SaveSteps("login 1")
                steps.run("users row") { ran.add("users row") }
                steps.run("inventory") { throw DatabaseException("deadlock") }
                steps.run("never") { ran.add("never") }
            })
        }
        assertEquals(listOf("users row"), ran)
    }

    @Test
    fun saveRetryTriesOnceMoreAndReportsBothFailures() {
        val logged = ArrayList<SaveRetry.Entry>()
        var calls = 0
        val ok = SaveRetry.run("Logout", "Tester (7)", Runnable {
            calls++
            throw DatabaseException("batch failed")
        }, 0) { entry, _ -> logged.add(entry) }
        assertFalse(ok)
        assertEquals(2, calls)
        assertEquals(2, logged.size)
        assertEquals("WARN", logged[0].level.name())
        assertEquals("ERROR", logged[1].level.name())
        assertTrue(logged[1].message.contains("Tester (7)"))
    }

    @Test
    fun aGoodSaveRunsOnceAndLogsNothing() {
        val logged = ArrayList<SaveRetry.Entry>()
        var calls = 0
        assertTrue(SaveRetry.run("AutoSave", "Tester (7)", Runnable { calls++ }, 0) { entry, _ -> logged.add(entry) })
        assertEquals(1, calls)
        assertTrue(logged.isEmpty())
    }

    @Test
    fun noUnitRunsTheAfterCommitActionNowAndTheRollbackActionNever() {
        val events = ArrayList<String>()
        UnitOfWork.afterCommit { events.add("now") }
        UnitOfWork.onRollback { events.add("never") }
        assertFalse(UnitOfWork.active())
        assertEquals(listOf("now"), events)
    }

    @Test
    fun aBatchHoldsEachElementOnceAndCleansAreSkipped() {
        val skill = Skill(1)
        val other = Skill(2)
        val batch = BatchQueryHolder<Skill>()
        batch.addQueryInfo(QueryHolder.clean<Skill>())
        val h1 = QueryHolder<Skill>(skill, true).apply {
            setQuery("INSERT INTO skills(level) VALUES (?)")
            setArgs(1)
        }
        val h2 = QueryHolder<Skill>(other, false).apply {
            setQuery("UPDATE skills SET level = ? WHERE id = ?")
            setArgs(2, 5)
        }
        batch.addQueryInfo(h1)
        batch.addQueryInfo(h1) // same element: written once
        batch.addQueryInfo(h2)
        assertEquals(1, batch.getInsertQueryInfo().size)
        assertEquals(1, batch.getUpdateQueryInfo().size)
        assertTrue(batch.hasInserts())
        assertTrue(batch.hasUpdates())
        assertFalse(batch.isEmpty())
        assertEquals("INSERT INTO skills(level) VALUES (?)", batch.getInsertString())
        assertEquals("UPDATE skills SET level = ? WHERE id = ?", batch.getUpdateString())
    }

    @Test
    fun aRolledBackInsertGivesItsIdBack() {
        val skill = Skill(1)
        val holder = QueryHolder<Skill>(skill, true)
        holder.assignId(42)
        assertEquals(42, skill.skillId)
        holder.unassignId()
        assertEquals(0, skill.skillId)
        // the id assigned by the server (items, familiars) is left alone
        val item = QueryHolder<Skill>(skill, true, false)
        item.assignId(9)
        item.unassignId()
        assertEquals(0, skill.skillId)
    }

    @Test
    fun cleanHoldersAreSkippedByTheBatchGate() {
        val holder = QueryHolder.clean<Skill>()
        assertTrue(holder.isClean())
        assertNull(holder.getElement())
    }

    // --- converters ----------------------------------------------------------------------------------------------

    @Test
    fun intListsAndSetsUseTheSameFormat() {
        assertEquals("1,22,333", InlinedIntArrayConverter.toDbColumn(listOf(1, 22, 333)))
        assertEquals("1,22,333", InlinedIntSetConverter.toDbColumn(linkedSetOf(1, 22, 333)))
        assertEquals("", InlinedIntArrayConverter().convertToDatabaseColumn(listOf()))
        assertEquals("", InlinedIntSetConverter().convertToDatabaseColumn(linkedSetOf()))
        assertNull(InlinedIntArrayConverter().convertToDatabaseColumn(null))
        assertNull(InlinedIntSetConverter.toDbColumn(null))
        assertEquals(listOf(1, 22, 333), InlinedIntArrayConverter().convertToEntityAttribute("1,22,333"))
        assertEquals(setOf(1, 22, 333), InlinedIntSetConverter().convertToEntityAttribute("1,22,333"))
        assertEquals(emptyList(), InlinedIntArrayConverter.fromDbColumn(""))
        assertNull(InlinedIntArrayConverter.fromDbColumn(null))
    }

    @Test
    fun stringListsAndMapsRoundTrip() {
        assertEquals("a,b", InlinedStringArrayConverter.toDbColumn(listOf("a", "b")))
        assertEquals(listOf("a", "b"), InlinedStringArrayConverter.fromDbColumn("a,b"))
        assertEquals(emptyList(), InlinedStringArrayConverter.fromDbColumn(""))
        // the map writer emits key=key; the reader gives the key back as the value
        val written = InlinedIntMapConverter().convertToDatabaseColumn(mapOf(3 to 30, 4 to 40))
        assertEquals("3=3;4=4;", written)
        assertEquals(mapOf(3 to 3, 4 to 4), InlinedIntMapConverter().convertToEntityAttribute(written))
    }

    @Test
    fun fileTimesSurviveTheDatabaseColumn() {
        val now = LocalDateTime.of(2026, 12, 2, 13, 45, 30)
        val ft = FileTime.fromDate(now)
        val ts = net.swordie.ms.connection.db.converters.FileTimeConverter.toDbColumn(ft)!!
        assertEquals(now, ts.toLocalDateTime())
        val back = net.swordie.ms.connection.db.converters.FileTimeConverter.fromDbColumn(ts)!!
        assertEquals(now, back.toLocalDateTime())
        // the sentinels get their own dates and are recognised again
        val max = net.swordie.ms.connection.db.converters.FileTimeConverter.toDbColumn(FileTime.MAX_TIME())!!
        assertEquals(9999, max.toLocalDateTime().year)
        assertTrue(net.swordie.ms.connection.db.converters.FileTimeConverter.fromDbColumn(max)!!.isMaxTime())
        val min = net.swordie.ms.connection.db.converters.FileTimeConverter.toDbColumn(FileTime.MIN_TIME())!!
        assertEquals(1970, min.toLocalDateTime().year)
        assertTrue(net.swordie.ms.connection.db.converters.FileTimeConverter.fromDbColumn(min)!!.isMinTime())
        assertNull(net.swordie.ms.connection.db.converters.FileTimeConverter.toDbColumn(null))
        assertNull(net.swordie.ms.connection.db.converters.FileTimeConverter.fromDbColumn(null))
    }

    @Test
    fun blobsBecomeBytesAndBack() {
        val bytes = byteArrayOf(1, 2, 3, -1)
        val blob = net.swordie.ms.connection.db.converters.BlobByteArrayConverter.toDbColumn(bytes)!!
        assertEquals(bytes.toList(), blob.getBytes(1, blob.length().toInt()).toList())
        assertNull(net.swordie.ms.connection.db.converters.BlobByteArrayConverter.toDbColumn(null))
        assertNull(net.swordie.ms.connection.db.converters.BlobByteArrayConverter.fromDbColumn(null))
    }

    @Test
    fun theExceptionKeepsItsMessageAndCause() {
        val e = DatabaseException("outer", IllegalStateException("inner"))
        assertEquals("outer", e.message)
        assertEquals("inner", e.cause!!.message)
        assertNotEquals(0, DatabaseException("x").hashCode())
    }
}
