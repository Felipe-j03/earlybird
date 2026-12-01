import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.awt.image.WritableRaster;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/**
 * The home page's logo cloud (issue #98): each company's logo as a light silhouette on a transparent background, so
 * it sits quietly on the night sky instead of in a white box:
 * {@code java -Djava.awt.headless=true scripts/logos/LogoCloud.java src/main/resources/static/logos
 * src/main/resources/static/img/cloud stripe.com openai.com ...} (the domains in WebController.LOGO_CLOUD).
 *
 * <p>From each alert card: the white margin trimmed, the logo scaled to {@link #H} pixels high (shown at half that,
 * sharp on high-density screens) and at most {@link #MAX_W} wide, then every pixel turned cloud-white with an opacity
 * that follows how dark it was on the card. A coloured logo becomes a soft grey one, as in any logo wall. Uses
 * LogoThumbs' trim and scaling (Java 22+ runs the two source files together).
 */
public class LogoCloud {

    static final int H = 80, MAX_W = 280;
    /** The site's cloud colour, #EEF1F6. */
    static final int CLOUD = 0xEEF1F6;
    static final int STEPS = 16;

    public static void main(String[] args) throws IOException {
        Path in = Path.of(args[0]), out = Path.of(args[1]);
        Files.createDirectories(out);
        long bytes = 0;
        for (int i = 2; i < args.length; i++) {
            BufferedImage card = ImageIO.read(in.resolve(args[i] + ".png").toFile());
            BufferedImage logo = LogoThumbs.trim(card);
            double scale = Math.min((double) H / logo.getHeight(), (double) MAX_W / logo.getWidth());
            int w = Math.max(1, (int) Math.round(logo.getWidth() * scale));
            int h = Math.max(1, (int) Math.round(logo.getHeight() * scale));
            BufferedImage current = logo;
            while (current.getWidth() / 2 >= w && current.getHeight() / 2 >= h) {
                current = LogoThumbs.scaled(current, current.getWidth() / 2, current.getHeight() / 2);
            }
            BufferedImage silhouette = silhouette(LogoThumbs.scaled(current, w, h));
            Path target = out.resolve(args[i] + ".png");
            ImageIO.write(silhouette, "png", target.toFile());
            bytes += Files.size(target);
        }
        System.out.printf("%d logos -> %s, %d KB in all%n", args.length - 2, out, bytes / 1024);
    }

    /**
     * Cloud-white everywhere; opaque where the card was darkest, clear where it was white. Sixteen steps of opacity in
     * a 4-bit palette, which keeps each file near 1 KB.
     */
    static BufferedImage silhouette(BufferedImage logo) {
        int darkest = 255;
        for (int y = 0; y < logo.getHeight(); y++) {
            for (int x = 0; x < logo.getWidth(); x++) {
                darkest = Math.min(darkest, luminance(logo.getRGB(x, y)));
            }
        }
        double range = Math.max(1, 255 - darkest);
        byte[] r = new byte[STEPS], g = new byte[STEPS], b = new byte[STEPS], a = new byte[STEPS];
        for (int i = 0; i < STEPS; i++) {
            r[i] = (byte) (CLOUD >> 16);
            g[i] = (byte) (CLOUD >> 8);
            b[i] = (byte) CLOUD;
            a[i] = (byte) Math.round(255.0 * i / (STEPS - 1));
        }
        BufferedImage out = new BufferedImage(logo.getWidth(), logo.getHeight(), BufferedImage.TYPE_BYTE_BINARY,
                new IndexColorModel(4, STEPS, r, g, b, a));
        WritableRaster raster = out.getRaster();
        for (int y = 0; y < logo.getHeight(); y++) {
            for (int x = 0; x < logo.getWidth(); x++) {
                double ink = Math.min(1, Math.max(0, (255 - luminance(logo.getRGB(x, y))) / range));
                raster.setSample(x, y, 0, (int) Math.round(ink * (STEPS - 1)));
            }
        }
        return out;
    }

    static int luminance(int rgb) {
        int r = (rgb >> 16) & 0xff, g = (rgb >> 8) & 0xff, b = rgb & 0xff;
        return (int) Math.round(0.2126 * r + 0.7152 * g + 0.0722 * b);
    }
}
