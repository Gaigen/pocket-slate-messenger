package com.gaigen.slatemessenger;

import javax.imageio.ImageIO;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

public final class MessengerPhoto {
    // Minecraft 1.20.1 allows 32 KiB in a serverbound custom payload, including the caption and headers.
    public static final int MAX_BYTES = 24 * 1024;
    public static final int MAX_EDGE = 480;

    private MessengerPhoto() {}

    static boolean valid(byte[] bytes) {
        if (bytes == null || bytes.length < 4 || bytes.length > MAX_BYTES
                || bytes[bytes.length - 2] != (byte) 0xff || bytes[bytes.length - 1] != (byte) 0xd9) {
            return false;
        }
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            read(input, "JPEG", MAX_EDGE);
            return true;
        } catch (IOException | RuntimeException invalid) {
            return false;
        }
    }

    public static BufferedImage read(ImageInputStream input, String format, int maxEdge) throws IOException {
        var readers = ImageIO.getImageReaders(input);
        if (!readers.hasNext()) throw new IOException("Unknown photo format");
        var reader = readers.next();
        try {
            if (!format.equalsIgnoreCase(reader.getFormatName())) throw new IOException("Unexpected photo format");
            reader.setInput(input, true, true);
            int width = reader.getWidth(0);
            int height = reader.getHeight(0);
            if (width < 1 || height < 1 || width > maxEdge || height > maxEdge) {
                throw new IOException("Photo exceeds the dimension limit");
            }
            return reader.read(0);
        } finally {
            reader.dispose();
        }
    }
}
