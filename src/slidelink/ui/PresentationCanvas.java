package slidelink.ui;

import slidelink.slides.SlideDeck;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/** Draws the scaled slide and overlays the latest laser position received by the server. */
public final class PresentationCanvas extends JPanel {
    private final SlideDeck deck;
    private int slide = 1;
    private double pointerX = -1, pointerY = -1;
    private long pointerUpdated;

    public PresentationCanvas(SlideDeck deck) {
        this.deck = deck;
        setBackground(Color.BLACK);
        // Show the latest UDP position briefly, then let the pointer disappear.
        new Timer(50, e -> repaint()).start();
    }
    public void setSlide(int slide) { this.slide = slide; repaint(); }
    public void setPointer(double x, double y) { pointerX = x; pointerY = y; pointerUpdated = System.currentTimeMillis(); repaint(); }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        BufferedImage image = deck.imageAt(slide);
        double scale = Math.min(getWidth() / (double) image.getWidth(), getHeight() / (double) image.getHeight());
        int width = (int) (image.getWidth() * scale), height = (int) (image.getHeight() * scale);
        int left = (getWidth() - width) / 2, top = (getHeight() - height) / 2;
        g.drawImage(image, left, top, width, height, null);
        if (pointerX >= 0 && System.currentTimeMillis() - pointerUpdated < 700) {
            int x = left + (int) (pointerX * width), y = top + (int) (pointerY * height);
            g.setColor(new Color(255, 35, 55, 90)); g.fillOval(x - 22, y - 22, 44, 44);
            g.setColor(new Color(255, 50, 65)); g.fillOval(x - 8, y - 8, 16, 16);
            g.setColor(Color.WHITE); g.drawOval(x - 8, y - 8, 16, 16);
        }
        g.dispose();
    }
}
