package net.swordie.ms.client.guild

import java.io.ByteArrayInputStream
import java.io.IOException
import javax.imageio.ImageIO
import javax.imageio.stream.MemoryCacheImageInputStream

/** A custom guild emblem upload: a 17 x 17 PNG or JPEG. */
object GuildEmblemImage {

    private const val SIZE = 17

    @JvmStatic
    fun isValid(image: ByteArray): Boolean =
        try {
            MemoryCacheImageInputStream(ByteArrayInputStream(image)).use { input ->
                val readers = ImageIO.getImageReaders(input)
                if (!readers.hasNext()) {
                    false
                } else {
                    val reader = readers.next()
                    try {
                        reader.setInput(input, true, true)
                        val format = reader.formatName
                        (format.equals("PNG", ignoreCase = true) || format.equals("JPEG", ignoreCase = true)) &&
                            reader.getWidth(0) == SIZE && reader.getHeight(0) == SIZE && reader.read(0) != null
                    } finally {
                        reader.dispose()
                    }
                }
            }
        } catch (e: IOException) {
            false
        } catch (e: RuntimeException) {
            false
        }
}
