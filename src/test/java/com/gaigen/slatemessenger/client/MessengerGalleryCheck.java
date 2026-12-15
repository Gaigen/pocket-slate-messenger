package com.gaigen.slatemessenger.client;

import com.gaigen.slatemessenger.MessengerPhoto;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Comparator;
import java.util.Random;
import java.util.UUID;

public final class MessengerGalleryCheck {
    private MessengerGalleryCheck() {}

    public static void verify() throws IOException {
        Path directory = Files.createTempDirectory("messenger-gallery");
        try {
            var legacy = Files.createDirectories(directory.resolve("screenshots/retroconsole-media"));
            UUID legacyPhoto = UUID.randomUUID();
            ImageIO.write(new BufferedImage(64, 32, BufferedImage.TYPE_INT_RGB), "PNG",
                    legacy.resolve("phone-" + legacyPhoto + ".png").toFile());
            check(MessengerGallery.list(directory).get(0).id().equals(legacyPhoto), "Legacy gallery imports");

            var gallery = Files.createDirectories(directory.resolve("screenshots/pocket-slate"));
            UUID drawing = UUID.randomUUID();
            UUID photo = UUID.randomUUID();
            var artwork = gallery.resolve("phone-drawing-" + drawing + ".png");
            var snapshot = gallery.resolve("phone-" + photo + ".png");
            var noise = new BufferedImage(720, 480, BufferedImage.TYPE_INT_RGB);
            var random = new Random(12);
            for (int y = 0; y < noise.getHeight(); y++) {
                for (int x = 0; x < noise.getWidth(); x++) noise.setRGB(x, y, random.nextInt());
            }
            ImageIO.write(noise, "PNG", snapshot.toFile());
            ImageIO.write(new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB), "PNG", artwork.toFile());
            Files.copy(artwork, gallery.resolve("ordinary-minecraft-screenshot.png"));
            Files.setLastModifiedTime(artwork, FileTime.fromMillis(2_000));
            Files.setLastModifiedTime(snapshot, FileTime.fromMillis(3_000));

            var items = MessengerGallery.list(directory);
            check(items.size() == 2, "Current gallery with only Pocket Slate images");
            check(items.get(0).id().equals(photo) && !items.get(0).drawing(), "Newest camera photo first");
            check(items.get(1).id().equals(drawing) && items.get(1).drawing(), "Drawing recognized");
            byte[] attachment = MessengerGallery.attachment(items.get(0));
            check(attachment.length <= MessengerPhoto.MAX_BYTES, "Detailed screenshot compressed to the packet limit");
            try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(attachment))) {
                var decoded = MessengerPhoto.read(input, "JPEG", MessengerPhoto.MAX_EDGE);
                check(Math.abs(decoded.getWidth() * 2 - decoded.getHeight() * 3) <= 2, "Aspect ratio preserved");
            }
            check(MessengerGallery.dataUri(MessengerGallery.thumbnail(items.get(1))).startsWith("data:image/jpeg;base64,"),
                    "A drawing produces a gallery thumbnail");
        } finally {
            try (var paths = Files.walk(directory)) {
                for (var path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
            }
        }
    }

    private static void check(boolean passed, String description) {
        if (!passed) throw new AssertionError(description);
    }
}
