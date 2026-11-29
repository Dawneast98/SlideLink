package slidelink.ui;

import slidelink.network.*;
import slidelink.slides.SlideDeck;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;

/** Server screen showing the slide, received pointer, and server status. */
public final class ServerPresentationFrame extends JFrame {
    private final SlideDeck deck = new SlideDeck();
    private final PresentationState state = new PresentationState(deck.size());
    private final PresentationCanvas canvas = new PresentationCanvas(deck);
    private final JTextArea logArea = new JTextArea();
    private final JLabel connectionLabel = Theme.label("● Waiting for client");
    private final JLabel slideLabel = Theme.label("Slide 1 / 5 · READY");
    private final JLabel statsLabel = Theme.muted("TCP 0/0 · UDP received 0 · accepted 0");
    private final PresentationServer server;
    private boolean fullScreen;
    private boolean reconfiguringWindow;

    public ServerPresentationFrame(int tcpPort, int udpPort) throws IOException {
        super("SlideLink · Server Presentation");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 680)); setSize(1280, 790); setLocationByPlatform(true);
        server = new PresentationServer(tcpPort, udpPort, state, new ServerEvents() {
            @Override public void onLog(String message) { log(message); }
            @Override public void onConnectionChanged(boolean connected, String peer) { onEdt(() -> {
                connectionLabel.setText((connected ? "● Connected: " : "● Waiting for client") + (connected ? peer : ""));
                connectionLabel.setForeground(connected ? Theme.SUCCESS : Theme.MUTED);
            }); }
            @Override public void onStateChanged(PresentationState.Snapshot snapshot) { updateState(snapshot); }
            @Override public void onPointer(long seq, double x, double y) { onEdt(() -> canvas.setPointer(x, y)); }
        });
        buildUi(tcpPort, udpPort);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "exitFullScreen");
        getRootPane().getActionMap().put("exitFullScreen", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { if (fullScreen) toggleFullScreen(); }
        });
        server.start();
        new Timer(500, e -> refreshStats()).start();
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) {
                // Full-screen transitions also dispose the window, but must not stop the server.
                if (reconfiguringWindow) {
                    // WINDOW_CLOSED can arrive asynchronously, so clear the flag here.
                    reconfiguringWindow = false;
                    return;
                }
                server.close();
            }
        });
    }

    private void buildUi(int tcpPort, int udpPort) {
        JPanel root = new JPanel(new BorderLayout(12, 12)); root.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16)); root.setBackground(Theme.BACKGROUND);
        root.add(header(tcpPort, udpPort), BorderLayout.NORTH);
        root.add(canvas, BorderLayout.CENTER);
        root.add(sidebar(), BorderLayout.EAST);
        setContentPane(root);
    }
    private JComponent header(int tcpPort, int udpPort) {
        JPanel h = new JPanel(new BorderLayout()); h.setOpaque(false);
        JPanel labels = new JPanel(); labels.setOpaque(false); labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel title = Theme.label("SLIDELINK  /  SERVER PRESENTATION"); title.setFont(new Font("SansSerif", Font.BOLD, 20)); labels.add(title);
        labels.add(Theme.muted("TCP :" + tcpPort + "  ·  UDP :" + udpPort + "  ·  localhost default")); h.add(labels, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); actions.setOpaque(false);
        JButton load = Theme.button("Load PNG / JPG"); load.addActionListener(e -> loadImages());
        JButton reset = Theme.button("Default 5 slides"); reset.addActionListener(e -> { deck.restoreDefaults(); state.setSlideCount(deck.size()); updateState(state.snapshot()); log("UI | Restored the five default slides"); });
        JButton fullscreen = Theme.accentButton("Full screen"); fullscreen.addActionListener(e -> toggleFullScreen());
        actions.add(load); actions.add(reset); actions.add(fullscreen); h.add(actions, BorderLayout.EAST); return h;
    }
    private JComponent sidebar() {
        JPanel side = new JPanel(); side.setBackground(Theme.BACKGROUND); side.setPreferredSize(new Dimension(305, 0)); side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        JPanel stateCard = Theme.card(); stateCard.setLayout(new BoxLayout(stateCard, BoxLayout.Y_AXIS));
        connectionLabel.setForeground(Theme.MUTED); stateCard.add(connectionLabel); stateCard.add(Box.createVerticalStrut(10)); stateCard.add(slideLabel); stateCard.add(Box.createVerticalStrut(6)); stateCard.add(statsLabel); side.add(stateCard); side.add(Box.createVerticalStrut(10));
        JPanel control = Theme.card(); control.setLayout(new GridLayout(2, 2, 8, 8));
        JButton start = Theme.accentButton("Start"); start.addActionListener(e -> localCommand("START"));
        JButton end = Theme.button("End"); end.addActionListener(e -> localCommand("END"));
        JButton prev = Theme.button("◀ Previous"); prev.addActionListener(e -> localCommand("PREV"));
        JButton next = Theme.button("Next ▶"); next.addActionListener(e -> localCommand("NEXT"));
        control.add(start); control.add(end); control.add(prev); control.add(next); side.add(control); side.add(Box.createVerticalStrut(10));
        JLabel logTitle = Theme.muted("REAL-TIME NETWORK LOG"); side.add(logTitle); side.add(Box.createVerticalStrut(5));
        logArea.setEditable(false); logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11)); logArea.setRows(15); JScrollPane scroll = new JScrollPane(logArea); scroll.setBorder(BorderFactory.createLineBorder(new Color(51,65,85))); side.add(scroll); return side;
    }
    private void localCommand(String command) {
        switch (command) { case "START" -> state.start(); case "END" -> state.end(); case "NEXT" -> state.next(); case "PREV" -> state.previous(); }
        updateState(state.snapshot()); log("UI | " + command);
    }
    private void updateState(PresentationState.Snapshot snapshot) { onEdt(() -> {
        canvas.setSlide(snapshot.slide()); slideLabel.setText("Slide " + snapshot.slide() + " / " + deck.size() + " · " + (snapshot.presenting() ? "PRESENTING" : "READY"));
        slideLabel.setForeground(snapshot.presenting() ? Theme.SUCCESS : Theme.TEXT);
    }); }
    private void refreshStats() { NetworkStats.Snapshot s = server.stats(); statsLabel.setText("TCP " + s.tcpReceived() + "← / " + s.tcpSent() + "→ · UDP " + s.udpReceived() + " recv · " + s.udpAccepted() + " shown"); }
    private void loadImages() {
        JFileChooser chooser = new JFileChooser(); chooser.setMultiSelectionEnabled(true); chooser.setFileFilter(new FileNameExtensionFilter("PNG / JPG images", "png", "jpg", "jpeg"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try { File[] files = chooser.getSelectedFiles(); deck.loadImages(files); state.setSlideCount(deck.size()); updateState(state.snapshot()); log("UI | Loaded " + deck.size() + " user slides"); }
        catch (IOException e) { JOptionPane.showMessageDialog(this, e.getMessage(), "Slide load error", JOptionPane.ERROR_MESSAGE); }
    }
    private void toggleFullScreen() {
        GraphicsDevice d = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        fullScreen = !fullScreen;
        reconfiguringWindow = true;
        dispose();
        setUndecorated(fullScreen);
        d.setFullScreenWindow(fullScreen ? this : null);
        setVisible(true);
    }
    private void log(String text) { onEdt(() -> { logArea.append(String.format("[%tT] %s%n", System.currentTimeMillis(), text)); logArea.setCaretPosition(logArea.getDocument().getLength()); }); }
    private static void onEdt(Runnable r) { if (SwingUtilities.isEventDispatchThread()) r.run(); else SwingUtilities.invokeLater(r); }
}
