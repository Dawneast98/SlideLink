package slidelink;

import slidelink.tests.NetworkIntegrationTest;
import slidelink.ui.*;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;

/** Start screen and JAR self-test entry point. */
public final class SlideLinkApp {
    private SlideLinkApp() { }
    public static void main(String[] args) {
        if (args.length > 0 && "--self-test".equals(args[0])) { NetworkIntegrationTest.runOrThrow(); return; }
        SwingUtilities.invokeLater(() -> { Theme.install(); new StartFrame().setVisible(true); });
    }

    private static final class StartFrame extends JFrame {
        StartFrame() {
            super("SlideLink"); setDefaultCloseOperation(DISPOSE_ON_CLOSE); setSize(850, 570); setMinimumSize(new Dimension(760, 520)); setLocationRelativeTo(null); build();
        }
        private void build() {
            JPanel root = new JPanel(new BorderLayout()); root.setBackground(Theme.BACKGROUND); root.setBorder(BorderFactory.createEmptyBorder(42, 54, 42, 54));
            JPanel hero = new JPanel(); hero.setOpaque(false); hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS)); JLabel brand = Theme.label("SLIDE"); brand.setFont(new Font("SansSerif", Font.BOLD, 46)); JLabel link = new JLabel("LINK"); link.setForeground(Theme.ACCENT); link.setFont(new Font("SansSerif", Font.BOLD, 46)); hero.add(brand); hero.add(link); hero.add(Box.createVerticalStrut(12)); JLabel sub = Theme.muted("Real-time Remote Presentation Control System"); sub.setFont(sub.getFont().deriveFont(17f)); hero.add(sub); JLabel detail = Theme.muted("TCP commands  ·  UDP laser pointer  ·  Java Swing"); detail.setFont(detail.getFont().deriveFont(13f)); hero.add(Box.createVerticalStrut(7)); hero.add(detail); root.add(hero, BorderLayout.NORTH);
            JPanel choices = new JPanel(new GridLayout(1, 3, 14, 0)); choices.setOpaque(false); choices.setBorder(BorderFactory.createEmptyBorder(38, 0, 10, 0)); choices.add(choice("Server Presentation", "Start the slide server on TCP 5000 / UDP 5001.", "Start server", this::openServer)); choices.add(choice("Remote Controller", "Connect to localhost or a LAN IP address.", "Open controller", this::openClient)); choices.add(choice("Local Demo", "Open both windows and connect through 127.0.0.1.", "Run local demo", this::openDemo)); root.add(choices, BorderLayout.CENTER);
            JLabel footer = Theme.muted("For LAN use, start Server on the presentation PC, then enter its IP address in Remote Controller."); root.add(footer, BorderLayout.SOUTH); setContentPane(root);
        }
        private JPanel choice(String title, String description, String button, Runnable action) { JPanel p = Theme.card(); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); JLabel h = Theme.label(title); h.setFont(new Font("SansSerif", Font.BOLD, 16)); p.add(h); p.add(Box.createVerticalStrut(12)); JTextArea d = new JTextArea(description); d.setEditable(false); d.setLineWrap(true); d.setWrapStyleWord(true); d.setOpaque(false); d.setForeground(Theme.MUTED); d.setFont(new Font("SansSerif", Font.PLAIN, 13)); p.add(d); p.add(Box.createVerticalGlue()); JButton b = Theme.accentButton(button); b.setAlignmentX(Component.LEFT_ALIGNMENT); b.addActionListener(e -> action.run()); p.add(b); return p; }
        private void openServer() { try { new ServerPresentationFrame(5000, 5001).setVisible(true); } catch (IOException e) { showPortError(e); } }
        private void openClient() { new RemoteControlFrame().setVisible(true); }
        private void openDemo() { try { ServerPresentationFrame server = new ServerPresentationFrame(5000, 5001); server.setVisible(true); RemoteControlFrame remote = new RemoteControlFrame(); remote.setVisible(true); remote.connectToLocalDemo(); } catch (IOException e) { showPortError(e); } }
        private void showPortError(IOException e) { JOptionPane.showMessageDialog(this, e.getMessage() + "\nClose the other SlideLink instance or program and try again.", "Port unavailable", JOptionPane.ERROR_MESSAGE); }
    }
}
