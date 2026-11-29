package slidelink.ui;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;

public final class Theme {
    public static final Color BACKGROUND = new Color(10, 16, 28);
    public static final Color SURFACE = new Color(22, 31, 48);
    public static final Color SURFACE_2 = new Color(31, 43, 65);
    public static final Color TEXT = new Color(241, 245, 249);
    public static final Color MUTED = new Color(148, 163, 184);
    public static final Color ACCENT = new Color(56, 189, 248);
    public static final Color SUCCESS = new Color(74, 222, 128);
    public static final Color DANGER = new Color(251, 113, 133);
    private Theme() { }

    public static void install() {
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Button.font", new Font("SansSerif", Font.BOLD, 13));
        UIManager.put("TextField.background", SURFACE_2);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextField.caretForeground", TEXT);
        UIManager.put("TextArea.background", new Color(8, 13, 23));
        UIManager.put("TextArea.foreground", new Color(186, 230, 253));
        UIManager.put("ScrollPane.background", SURFACE);
    }

    public static JButton button(String text) {
        JButton b = new JButton(text);
        b.setBackground(SURFACE_2); b.setForeground(TEXT); b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        return b;
    }
    public static JButton accentButton(String text) {
        JButton b = button(text); b.setBackground(ACCENT); b.setForeground(new Color(4, 22, 35)); return b;
    }
    public static Border cardBorder() { return BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(51, 65, 85)), BorderFactory.createEmptyBorder(14, 16, 14, 16)); }
    public static JPanel card() { JPanel p = new JPanel(); p.setBackground(SURFACE); p.setBorder(cardBorder()); return p; }
    public static JLabel label(String text) { JLabel l = new JLabel(text); l.setForeground(TEXT); return l; }
    public static JLabel muted(String text) { JLabel l = label(text); l.setForeground(MUTED); return l; }
}
