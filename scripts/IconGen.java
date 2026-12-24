import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;

/**
 * Legacy launcher icons (PNG): a #0071e3 rounded square (rx 17/64) with the white Fazo mark of assets/logo.svg
 * (assets/logo-small.svg up to 72 px). Run from the repository root. Android 8+ uses the adaptive icon (mipmap-anydpi); these PNGs are the fallback.
 *
 *   java scripts/IconGen.java app/src/main/res
 */
public class IconGen {
    static final Color BLUE = new Color(0x00, 0x71, 0xE3);
    static final int[] SIZES = {48, 72, 96, 144, 192};
    static final String[] DENSITIES = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};

    public static void main(String[] args) throws Exception {
        File res = new File(args.length > 0 ? args[0] : "app/src/main/res");
        for (int i = 0; i < SIZES.length; i++) {
            File dir = new File(res, "mipmap-" + DENSITIES[i]);
            dir.mkdirs();
            ImageIO.write(render(SIZES[i], false), "png", new File(dir, "ic_launcher.png"));
            ImageIO.write(render(SIZES[i], true), "png", new File(dir, "ic_launcher_round.png"));
        }
        if (args.length > 1) ImageIO.write(render(Integer.parseInt(args[2]), false), "png", new File(args[1]));
    }

    /** The outlines of a mark file as one shape: absolute M, C, Q, L and Z on a 256-unit grid. */
    static Path2D.Double mark(String file) throws Exception {
        Path2D.Double shape = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Matcher outline = Pattern.compile(" d=\"([^\"]+)\"").matcher(Files.readString(Path.of("assets", file)));
        while (outline.find()) {
            Matcher step = Pattern.compile("([MCQLZ])([^MCQLZ]*)").matcher(outline.group(1));
            while (step.find()) {
                Matcher number = Pattern.compile("-?\\d*\\.?\\d+").matcher(step.group(2));
                double[] v = number.results().mapToDouble(m -> Double.parseDouble(m.group())).toArray();
                int each = switch (step.group(1)) { case "C" -> 6; case "Q" -> 4; case "Z" -> 0; default -> 2; };
                if (each == 0) shape.closePath();
                for (int i = 0; each > 0 && i + each <= v.length; i += each) {
                    switch (step.group(1)) {
                        case "M" -> shape.moveTo(v[i], v[i + 1]);
                        case "L" -> shape.lineTo(v[i], v[i + 1]);
                        case "Q" -> shape.quadTo(v[i], v[i + 1], v[i + 2], v[i + 3]);
                        default -> shape.curveTo(v[i], v[i + 1], v[i + 2], v[i + 3], v[i + 4], v[i + 5]);
                    }
                }
            }
        }
        return shape;
    }

    /** Square: 44/48 of the canvas (legacy keyline). Round: a 44/48 circle, the mark a little smaller to stay inside. */
    static BufferedImage render(int size, boolean round) throws Exception {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        double tile = size * 44.0 / 48.0;
        double origin = (size - tile) / 2.0;
        double unit = tile / 64.0;
        g.setColor(BLUE);
        if (round) {
            g.fill(new Ellipse2D.Double(origin, origin, tile, tile));
        } else {
            g.fill(new RoundRectangle2D.Double(origin, origin, tile, tile, 34 * unit, 34 * unit));
        }
        boolean small = size <= 72;
        double share = (small ? 0.74 : 0.66) * (round ? 0.94 : 1);
        double scale = tile * share / 239.0;
        AffineTransform place = new AffineTransform();
        place.translate(size / 2.0, size / 2.0);
        place.scale(scale, scale);
        // Centre of the mark's bounding box.
        place.translate(-120.4, -124.75);
        g.setColor(Color.WHITE);
        g.fill(place.createTransformedShape(mark(small ? "logo-small.svg" : "logo.svg")));
        g.dispose();
        return img;
    }
}
