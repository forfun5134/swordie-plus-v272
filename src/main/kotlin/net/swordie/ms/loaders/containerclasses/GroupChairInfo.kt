package net.swordie.ms.loaders.containerclasses

import java.io.IOException
import java.io.RandomAccessFile

/**
 * Created on 3/2/2020.
 *
 * @author Asura
 */
class GroupChairInfo {
    private var height: Int = 0
    private var width: Int = 0
    private var invite: Boolean = false
    private var randomSit: Boolean = false
    private var randomMainSolo: Boolean = false

    private var emotions: MutableList<Int> = ArrayList()
    private var seats: Int = 0

    fun getHeight(): Int = height

    fun setHeight(height: Int) {
        this.height = height
    }

    fun getWidth(): Int = width

    fun setWidth(width: Int) {
        this.width = width
    }

    fun isInvite(): Boolean = invite

    fun setInvite(invite: Boolean) {
        this.invite = invite
    }

    fun isRandomSit(): Boolean = randomSit

    fun setRandomSit(randomSit: Boolean) {
        this.randomSit = randomSit
    }

    fun isRandomMainSolo(): Boolean = randomMainSolo

    fun setRandomMainSolo(randomMainSolo: Boolean) {
        this.randomMainSolo = randomMainSolo
    }

    fun getEmotions(): MutableList<Int> = emotions

    fun setEmotions(emotions: MutableList<Int>) {
        this.emotions = emotions
    }

    fun addEmotion(emotion: Int) {
        getEmotions().add(emotion)
    }

    fun getSeats(): Int = seats

    fun setSeats(seats: Int) {
        this.seats = seats
    }

    /** int height, int width, three booleans, short seat count then that many ints, int seats. */
    @Throws(IOException::class)
    fun write(raf: RandomAccessFile) {
        raf.writeInt(this.getHeight())
        raf.writeInt(this.getWidth())

        raf.writeBoolean(this.isInvite())
        raf.writeBoolean(this.isRandomSit())
        raf.writeBoolean(this.isRandomMainSolo())

        raf.writeShort(this.getEmotions().size)
        for (emotion in this.getEmotions()) {
            raf.writeInt(emotion)
        }

        raf.writeInt(this.getSeats())
    }

    companion object {
        @JvmStatic
        @Throws(IOException::class)
        fun load(raf: RandomAccessFile): GroupChairInfo {
            val gci = GroupChairInfo()
            gci.setHeight(raf.readInt())
            gci.setWidth(raf.readInt())

            gci.setInvite(raf.readBoolean())
            gci.setRandomSit(raf.readBoolean())
            gci.setRandomMainSolo(raf.readBoolean())

            val size = raf.readShort()
            for (i in 0 until size) {
                gci.addEmotion(raf.readInt())
            }

            gci.setSeats(raf.readInt())

            return gci
        }
    }
}
