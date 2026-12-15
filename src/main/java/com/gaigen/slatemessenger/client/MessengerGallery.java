package com.gaigen.slatemessenger.client;

import com.gaigen.slatemessenger.MessengerPhoto;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.stream.FileImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

final class MessengerGallery {
    static final int PAGE_SIZE = 12;
    private static final long MAX_FILE_BYTES = 20 * 1024 * 1024L;
    private static final Pattern FILE_NAME = Pattern.compile(
            "phone-(drawing-)?([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})\\.png");

    private MessengerGallery() {}

    static List<Item> list(Path gameDirectory) throws IOException {
        // Pocket Slate's gallery files are local to the same Minecraft profile.
        Path directory = gameDirectory.resolve("screenshots/pocket-slate");
        if (Files.notExists(directory)) directory = gameDirectory.resolve("screenshots/retroconsole-media");
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) return List.of();

        try (var files = Files.list(directory)) {
            return files.filter(file -> Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
                    .map(MessengerGallery::item)
                    .filter(java.util.Objects::nonNull)
                    .sorted(Comparator.comparingLong(Item::taken).reversed().thenComparing(Item::id))
                    .toList();
        }
    }

    private static Item item(Path file) {
        var name = FILE_NAME.matcher(file.getFileName().toString());
        if (!name.matches()) return null;
        try {
            return new Item(UUID.fromString(name.group(2)), file, Files.getLastModifiedTime(file).toMillis(),
                    name.group(1) != null);
        } catch (IOException gone) {
            return null;
        }
    }

    static byte[] thumbnail(Item item) throws IOException {
        return encode(read(item), 144, 0.72f);
    }

    static byte[] attachment(Item item) throws IOException {
        var source = read(item);
        for (int edge : new int[]{MessengerPhoto.MAX_EDGE, 360, 256, 192}) {
            byte[] jpeg = encode(source, edge, 0.76f);
            if (jpeg.length <= MessengerPhoto.MAX_BYTES) return jpeg;
        }
        throw new IOException("Unable to compress photo");
    }

    static String dataUri(byte[] photo) {
        return "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(photo);
    }

    private static BufferedImage read(Item item) throws IOException {
        if (!Files.isRegularFile(item.file, LinkOption.NOFOLLOW_LINKS) || Files.size(item.file) > MAX_FILE_BYTES) {
            throw new IOException("Gallery photo is unavailable");
        }
        try (var input = new FileImageInputStream(item.file.toFile())) {
            return MessengerPhoto.read(input, "PNG", 2048);
        }
    }

    private static byte[] encode(BufferedImage source, int edge, float quality) throws IOException {
        double scale = Math.min(1.0, (double) edge / Math.max(source.getWidth(), source.getHeight()));
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        var resized = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var graphics = resized.createGraphics();
        try {
            graphics.setColor(Color.BLACK);
            graphics.fillRect(0, 0, width, height);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        var bytes = new ByteArrayOutputStream();
        var writer = ImageIO.getImageWritersByFormatName("JPEG").next();
        try (var output = new MemoryCacheImageOutputStream(bytes)) {
            writer.setOutput(output);
            var parameters = writer.getDefaultWriteParam();
            parameters.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            parameters.setCompressionQuality(quality);
            writer.write(null, new IIOImage(resized, null, null), parameters);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }

    record Item(UUID id, Path file, long taken, boolean drawing) {}
}
