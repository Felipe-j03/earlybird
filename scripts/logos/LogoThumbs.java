import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

/**
 * Small logo tiles for the website's job lists (issue #94), cut from the alert logo cards:
 * {@code java -Djava.awt.headless=true scripts/logos/LogoThumbs.java src/main/resources/static/logos
 * src/main/resources/static/logos/mini}.
 *
 * <p>A card is 1200×600 and about 25 KB, far too heavy for a list of 50 jobs. Each tile is the card's logo, its white
 * margin trimmed, centred on a 128×80 white tile (shown at 64×40, sharp on high-density screens), and a few KB.
 */
public class LogoThumbs {

    static final int W = 128, H = 80, PAD = 10;

    public static void main(String[] args) throws IOException {
        Path in = Path.of(args[0]), out = Path.of(args[1]);
        Files.createDirectories(out);
        List<Path> cards;
        try (Stream<Path> files = Files.list(in)) {
            cards = files.filter(p -> p.getFileName().toString().endsWith(".png")).sorted().toList();
        }
        long bytes = 0;
        for (Path card : cards) {
            BufferedImage tile = tile(trim(ImageIO.read(card.toFile())));
            Path target = out.resolve(card.getFileName());
            ImageIO.write(tile, "png", target.toFile());
            bytes += Files.size(target);
        }
        System.out.printf("%d tiles -> %s, %d KB in all%n", cards.size(), out, bytes / 1024);
    }

    /** The smallest box around everything that isn't (nearly) white. */
    static BufferedImage trim(BufferedImage card) {
        int minX = card.getWidth(), minY = card.getHeight(), maxX = -1, maxY = -1;
        for (int y = 0; y < card.getHeight(); y++) {
            for (int x = 0; x < card.getWidth(); x++) {
                int rgb = card.getRGB(x, y);
                int r = (rgb >> 16) & 0xff, g = (rgb >> 8) & 0xff, b = rgb & 0xff;
                if (r < 240 || g < 240 || b < 240) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        return maxX < 0 ? card : card.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    /** The logo scaled to fit inside the tile's padding, centred on white, in steps of halving for a clean result. */
    static BufferedImage tile(BufferedImage logo) {
        double scale = Math.min((W - 2.0 * PAD) / logo.getWidth(), (H - 2.0 * PAD) / logo.getHeight());
        int w = Math.max(1, (int) Math.round(logo.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(logo.getHeight() * scale));
        BufferedImage current = logo;
        while (current.getWidth() / 2 >= w && current.getHeight() / 2 >= h) {
            current = scaled(current, current.getWidth() / 2, current.getHeight() / 2);
        }
        current = scaled(current, w, h);
        BufferedImage tile = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = tile.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, W, H);
        g.drawImage(current, (W - w) / 2, (H - h) / 2, null);
        g.dispose();
        return tile;
    }

    static BufferedImage scaled(BufferedImage source, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.drawImage(source, 0, 0, w, h, null);
        g.dispose();
        return out;
    }
}
