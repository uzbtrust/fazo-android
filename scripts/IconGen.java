import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Legacy launcher icons (PNG) from the same geometry as assets/icon-source.svg: a #0071e3 rounded square (rx 17/64)
 * with a white check. Android 8+ uses the adaptive icon (mipmap-anydpi); these PNGs are the fallback.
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

    /** Square: 44/48 of the canvas (legacy keyline). Round: a 44/48 circle. The check keeps the site icon's scale. */
    static BufferedImage render(int size, boolean round) {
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
        // In the circle the check sits on the circle's 72/108 adaptive scale, a little smaller than in the square.
        double checkUnit = round ? unit * 0.9 : unit;
        double checkOrigin = origin + (tile - 64 * checkUnit) / 2.0;
        Path2D.Double check = new Path2D.Double();
        check.moveTo(checkOrigin + 19.2 * checkUnit, checkOrigin + 33.0 * checkUnit);
        check.lineTo(checkOrigin + 27.5 * checkUnit, checkOrigin + 41.3 * checkUnit);
        check.lineTo(checkOrigin + 44.8 * checkUnit, checkOrigin + 22.6 * checkUnit);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke((float) (6 * checkUnit), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(check);
        g.dispose();
        return img;
    }
}
