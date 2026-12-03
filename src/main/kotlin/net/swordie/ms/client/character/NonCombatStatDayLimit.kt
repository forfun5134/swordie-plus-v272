package net.swordie.ms.client.character

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.connection.db.converters.FileTimeConverter
import net.swordie.ms.util.FileTime
import net.swordie.ms.util.ResetClock
import java.time.format.DateTimeFormatter
import javax.persistence.Convert
import javax.persistence.GeneratedValue
import javax.persistence.GenerationType
import javax.persistence.Id

class NonCombatStatDayLimit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private var id: Int = 0

    private var charisma: Short = 0
    private var charm: Short = 0
    private var insight: Short = 0
    private var will: Short = 0
    private var craft: Short = 0
    private var sense: Short = 0

    @Convert(converter = FileTimeConverter::class)
    private var lastUpdateCharmByCashPR: FileTime? = null
    private var charmByCashPR: Byte = 0

    constructor(
        charisma: Short, charm: Short, charmByCashPR: Byte, insight: Short, will: Short, craft: Short, sense: Short,
        lastUpdateCharmByCashPR: FileTime?,
    ) {
        this.charisma = charisma
        this.charm = charm
        this.charmByCashPR = charmByCashPR
        this.insight = insight
        this.will = will
        this.craft = craft
        this.sense = sense
        this.lastUpdateCharmByCashPR = lastUpdateCharmByCashPR
    }

    constructor()

    fun getCharm(): Short = charm

    fun setCharm(charm: Short) {
        this.charm = charm
    }

    fun getCharmByCashPR(): Byte = charmByCashPR

    fun setCharmByCashPR(charmByCashPR: Byte) {
        this.charmByCashPR = charmByCashPR
    }

    fun getInsight(): Short = insight

    fun setInsight(insight: Short) {
        this.insight = insight
    }

    fun getWill(): Short = will

    fun setWill(will: Short) {
        this.will = will
    }

    fun getCraft(): Short = craft

    fun setCraft(craft: Short) {
        this.craft = craft
    }

    fun getSense(): Short = sense

    fun setSense(sense: Short) {
        this.sense = sense
    }

    fun getLastUpdateCharmByCashPR(): FileTime? = lastUpdateCharmByCashPR

    fun setLastUpdateCharmByCashPR(lastUpdateCharmByCashPR: FileTime?) {
        this.lastUpdateCharmByCashPR = lastUpdateCharmByCashPR
    }

    /** 33 bytes: six ints, the cash-PR byte, a FileTime, and today's date as yyyyMMdd. */
    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getCharisma().toInt())
        outPacket.encodeInt(getInsight().toInt())
        outPacket.encodeInt(getWill().toInt())
        outPacket.encodeInt(getCraft().toInt())
        outPacket.encodeInt(getSense().toInt())
        outPacket.encodeInt(getCharm().toInt())
        outPacket.encodeByte(getCharmByCashPR())
        val lastUpdate = getLastUpdateCharmByCashPR()
        outPacket.encodeFT(lastUpdate ?: FileTime.MIN_TIME())
        outPacket.encodeInt(ResetClock.today().format(DateTimeFormatter.BASIC_ISO_DATE).toInt())
    }

    fun getCharisma(): Short = charisma

    fun setCharisma(charisma: Short) {
        this.charisma = charisma
    }

    fun getId(): Int = id

    fun setId(id: Int) {
        this.id = id
    }
}
