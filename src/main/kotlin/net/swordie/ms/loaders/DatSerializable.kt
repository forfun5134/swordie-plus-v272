package net.swordie.ms.loaders

import java.io.IOException
import java.io.RandomAccessFile

/** A data file object that reads and writes itself through a random access file. */
interface DatSerializable {

    @Throws(IOException::class)
    fun write(dos: RandomAccessFile)

    @Throws(IOException::class)
    fun load(dis: RandomAccessFile): DatSerializable
}
