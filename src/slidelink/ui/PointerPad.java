package slidelink.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.BiConsumer;

/** Converts mouse positions to normalized 0-1 coordinates for UDP transmission. */
public final class PointerPad extends JPanel {
    private final BiConsumer<Double, Double> listener;
    private int dotX = -1, dotY = -1;
    public PointerPad(BiConsumer<Double, Double> listener) {
        this.listener = listener;
        setPreferredSize(new Dimension(300, 185)); setBackground(new Color(12, 22, 38));
        setBorder(BorderFactory.createDashedBorder(Theme.ACCENT, 4, 4));
        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { update(e); }
            @Override public void mouseDragged(MouseEvent e) { update(e); }
        };
        addMouseListener(mouse); addMouseMotionListener(mouse);
    }
    private void update(MouseEvent e) {
        dotX = Math.max(0, Math.min(getWidth(), e.getX())); dotY = Math.max(0, Math.min(getHeight(), e.getY()));
        listener.accept(dotX / (double) Math.max(1, getWidth()), dotY / (double) Math.max(1, getHeight())); repaint();
    }
    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0); Graphics2D g = (Graphics2D) g0.create();
        g.setColor(Theme.MUTED); g.setFont(new Font("SansSerif", Font.PLAIN, 13)); g.drawString("Drag here to send UDP laser coordinates", 14, 23);
        g.setColor(new Color(56, 189, 248, 45)); g.drawLine(getWidth()/2, 35, getWidth()/2, getHeight()); g.drawLine(0, getHeight()/2, getWidth(), getHeight()/2);
        if (dotX >= 0) { g.setColor(new Color(255, 48, 72, 90)); g.fillOval(dotX-16, dotY-16, 32, 32); g.setColor(new Color(255, 60, 75)); g.fillOval(dotX-5, dotY-5, 10, 10); }
        g.dispose();
    }
}
