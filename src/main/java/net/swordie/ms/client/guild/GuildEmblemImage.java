package net.swordie.ms.client.guild;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;

/** A custom guild emblem upload: a 17 x 17 PNG or JPEG. */
public final class GuildEmblemImage {
    private static final int SIZE = 17;

    private GuildEmblemImage() { }

    public static boolean isValid(byte[] image) {
        try (var in = new MemoryCacheImageInputStream(new ByteArrayInputStream(image))) {
            var readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                return false;
            }
            var reader = readers.next();
            try {
                reader.setInput(in, true, true);
                String format = reader.getFormatName();
                return (format.equalsIgnoreCase("PNG") || format.equalsIgnoreCase("JPEG"))
                        && reader.getWidth(0) == SIZE && reader.getHeight(0) == SIZE && reader.read(0) != null;
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }
}
