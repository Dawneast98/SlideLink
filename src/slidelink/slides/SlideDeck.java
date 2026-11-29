package slidelink.slides;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Manages five built-in slides and user-selected PNG/JPG images. */
public final class SlideDeck {
    private List<BufferedImage> slides = createDefaultSlides();
    private boolean usingUserSlides;

    public synchronized int size() { return slides.size(); }
    public synchronized BufferedImage imageAt(int oneBasedIndex) {
        return slides.get(Math.max(0, Math.min(slides.size() - 1, oneBasedIndex - 1)));
    }
    public synchronized boolean isUsingUserSlides() { return usingUserSlides; }

    public synchronized int loadImages(File[] files) throws IOException {
        List<BufferedImage> loaded = new ArrayList<>();
        for (File file : files) {
            BufferedImage image = ImageIO.read(file);
            if (image == null) throw new IOException("Not a supported image file: " + file.getName());
            loaded.add(image);
        }
        if (loaded.isEmpty()) throw new IOException("Select PNG/JPG files to load.");
        slides = loaded;
        usingUserSlides = true;
        return slides.size();
    }

    public synchronized void restoreDefaults() {
        slides = createDefaultSlides();
        usingUserSlides = false;
    }

    private static List<BufferedImage> createDefaultSlides() {
        String[][] contents = {
                {"SlideLink", "Real-time remote presentation control with TCP and UDP"},
                {"TCP: Reliable Commands", "Deliver presentation commands with ordered, reliable communication"},
                {"UDP: Laser Pointer", "Low-latency pointer coordinates; outdated packets are ignored"},
                {"Live Network Monitor", "Observe message counts and application response times"},
                {"Thank You", "Computer Networks · Assignment No. 4"}
        };
        List<BufferedImage> result = new ArrayList<>();
        for (int i = 0; i < contents.length; i++) result.add(createSlide(i + 1, contents[i][0], contents[i][1]));
        return result;
    }

    private static BufferedImage createSlide(int number, String title, String subtitle) {
        int w = 1280, h = 720;
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        GradientPaint gradient = new GradientPaint(0, 0, new Color(15, 23, 42), w, h, new Color(30, 41, 59));
        g.setPaint(gradient); g.fillRect(0, 0, w, h);
        g.setColor(new Color(56, 189, 248, 35)); g.fill(new Ellipse2D.Double(860, -180, 520, 520));
        g.setColor(new Color(168, 85, 247, 38)); g.fill(new Ellipse2D.Double(-160, 440, 460, 460));
        g.setColor(new Color(56, 189, 248)); g.fillRoundRect(96, 112, 110, 8, 4, 4);
        g.setColor(Color.WHITE); g.setFont(new Font("SansSerif", Font.BOLD, 64)); g.drawString(title, 96, 260);
        g.setColor(new Color(203, 213, 225)); g.setFont(new Font("SansSerif", Font.PLAIN, 29));
        drawWrapped(g, subtitle, 96, 330, 900, 43);
        g.setColor(new Color(148, 163, 184)); g.setFont(new Font("SansSerif", Font.PLAIN, 20));
        g.drawString("SLIDELINK  /  COMPUTER NETWORKS", 96, 645);
        g.setColor(new Color(56, 189, 248)); g.setFont(new Font("SansSerif", Font.BOLD, 30));
        g.drawString(String.format("%02d", number), 1120, 642);
        g.dispose();
        return image;
    }

    private static void drawWrapped(Graphics2D g, String text, int x, int y, int maxWidth, int lineHeight) {
        StringBuilder line = new StringBuilder();
        int currentY = y;
        for (String word : text.split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (g.getFontMetrics().stringWidth(candidate) > maxWidth && !line.isEmpty()) {
                g.drawString(line.toString(), x, currentY); currentY += lineHeight; line = new StringBuilder(word);
            } else line = new StringBuilder(candidate);
        }
        if (!line.isEmpty()) g.drawString(line.toString(), x, currentY);
    }
}
