package slidelink.ui;

import slidelink.network.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;

/** Presenter control window; it can be opened before the server and reconnected. */
public final class RemoteControlFrame extends JFrame {
    private final JTextField hostField = new JTextField("127.0.0.1");
    private final JTextField tcpPortField = new JTextField("5000");
    private final JTextField udpPortField = new JTextField("5001");
    private final JTextArea logArea = new JTextArea();
    private final JLabel connectionLabel = Theme.label("● Disconnected");
    private final JLabel stateLabel = Theme.label("Slide ? · server state not received");
    private final JLabel rttLabel = Theme.muted("Application request/response: —");
    private final JLabel statsLabel = Theme.muted("TCP 0/0 · UDP 0 sent · simulated 0");
    private final JButton connectButton = Theme.accentButton("Connect");
    private final JButton disconnectButton = Theme.button("Disconnect");
    private final JSlider lossSlider = new JSlider(0, 100, 0);
    private final JLabel lossValue = Theme.muted("0% simulated loss");
    private final RemoteClient client;

    public RemoteControlFrame() {
        super("SlideLink · Remote Controller");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE); setMinimumSize(new Dimension(850, 650)); setSize(1020, 720); setLocationByPlatform(true);
        client = new RemoteClient(new ClientEvents() {
            @Override public void onLog(String message) { log(message); }
            @Override public void onConnectionChanged(boolean connected, String detail) { onEdt(() -> updateConnection(connected, detail)); }
            @Override public void onStateChanged(PresentationState.Snapshot state) { onEdt(() -> {
                stateLabel.setText("Slide " + state.slide() + " · " + (state.presenting() ? "PRESENTING" : "READY"));
                stateLabel.setForeground(state.presenting() ? Theme.SUCCESS : Theme.TEXT);
            }); }
            @Override public void onCommandResponse(String action, long milliseconds) { onEdt(() -> rttLabel.setText(milliseconds < 0 ? action + " response received" : action + " application request/response: " + milliseconds + " ms")); }
        });
        buildUi();
        new Timer(500, e -> refreshStats()).start();
        addWindowListener(new WindowAdapter() { @Override public void windowClosed(WindowEvent e) { client.close(); } });
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(12, 12)); root.setBackground(Theme.BACKGROUND); root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.add(header(), BorderLayout.NORTH);
        JPanel main = new JPanel(new GridLayout(1, 2, 12, 12)); main.setOpaque(false); main.add(leftColumn()); main.add(rightColumn()); root.add(main, BorderLayout.CENTER); setContentPane(root);
    }
    private JComponent header() {
        JPanel h = new JPanel(new BorderLayout()); h.setOpaque(false);
        JPanel titleBox = new JPanel(); titleBox.setOpaque(false); titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        JLabel title = Theme.label("SLIDELINK  /  REMOTE CONTROLLER"); title.setFont(new Font("SansSerif", Font.BOLD, 20)); titleBox.add(title); titleBox.add(Theme.muted("TCP commands + UDP real-time laser pointer")); h.add(titleBox, BorderLayout.WEST);
        connectionLabel.setForeground(Theme.DANGER); h.add(connectionLabel, BorderLayout.EAST); return h;
    }
    private JComponent leftColumn() {
        JPanel column = new JPanel(); column.setOpaque(false); column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        JPanel connection = Theme.card(); connection.setLayout(new GridBagLayout()); GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(4, 3, 4, 7); c.anchor = GridBagConstraints.WEST;
        addConnectionRow(connection, c, 0, "Server host", hostField); addConnectionRow(connection, c, 1, "TCP port", tcpPortField); addConnectionRow(connection, c, 2, "UDP port", udpPortField);
        c.gridx = 0; c.gridy = 3; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL; JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0)); buttons.setOpaque(false); buttons.add(connectButton); buttons.add(disconnectButton); connection.add(buttons, c);
        connectButton.addActionListener(e -> connect()); disconnectButton.addActionListener(e -> client.closeConnection()); column.add(connection); column.add(Box.createVerticalStrut(10));
        JPanel commands = Theme.card(); commands.setLayout(new BorderLayout(0, 10)); commands.add(Theme.muted("TCP PRESENTATION COMMANDS"), BorderLayout.NORTH); JPanel grid = new JPanel(new GridLayout(2, 2, 8, 8)); grid.setOpaque(false);
        addCommandButton(grid, "Start", "START", true); addCommandButton(grid, "End", "END", false); addCommandButton(grid, "◀ Previous", "PREV", false); addCommandButton(grid, "Next ▶", "NEXT", true); commands.add(grid, BorderLayout.CENTER); column.add(commands); column.add(Box.createVerticalStrut(10));
        JPanel measurements = Theme.card(); measurements.setLayout(new BoxLayout(measurements, BoxLayout.Y_AXIS)); measurements.add(stateLabel); measurements.add(Box.createVerticalStrut(8)); measurements.add(rttLabel); measurements.add(Box.createVerticalStrut(8)); measurements.add(statsLabel); JLabel note = Theme.muted("This measures app response, not TCP ACK RTT."); note.setFont(note.getFont().deriveFont(11f)); measurements.add(Box.createVerticalStrut(6)); measurements.add(note); column.add(measurements); return column;
    }
    private JComponent rightColumn() {
        JPanel column = new JPanel(); column.setOpaque(false); column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        JPanel pointer = Theme.card(); pointer.setLayout(new BorderLayout(0, 10)); pointer.add(Theme.muted("UDP LASER POINTER"), BorderLayout.NORTH); pointer.add(new PointerPad((x, y) -> client.sendPointer(x, y)), BorderLayout.CENTER); JPanel loss = new JPanel(new BorderLayout(8, 0)); loss.setOpaque(false); loss.add(Theme.muted("Loss simulation"), BorderLayout.WEST); lossSlider.setOpaque(false); lossSlider.setForeground(Theme.ACCENT); loss.add(lossSlider, BorderLayout.CENTER); loss.add(lossValue, BorderLayout.EAST); lossSlider.addChangeListener(e -> { client.setSimulatedLossPercent(lossSlider.getValue()); lossValue.setText(lossSlider.getValue() + "% simulated loss"); }); pointer.add(loss, BorderLayout.SOUTH); column.add(pointer); column.add(Box.createVerticalStrut(10));
        JLabel logTitle = Theme.muted("REAL-TIME NETWORK LOG"); column.add(logTitle); column.add(Box.createVerticalStrut(5)); logArea.setEditable(false); logArea.setLineWrap(true); logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11)); JScrollPane scroll = new JScrollPane(logArea); scroll.setBorder(BorderFactory.createLineBorder(new Color(51,65,85))); column.add(scroll); return column;
    }
    private void addConnectionRow(JPanel panel, GridBagConstraints c, int row, String title, JComponent value) { c.gridy = row; c.gridx = 0; c.gridwidth = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE; panel.add(Theme.muted(title), c); c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; panel.add(value, c); }
    private void addCommandButton(JPanel grid, String text, String command, boolean accent) { JButton b = accent ? Theme.accentButton(text) : Theme.button(text); b.addActionListener(e -> sendCommand(command)); grid.add(b); }
    private void connect() {
        try { client.connect(hostField.getText(), port(tcpPortField, "TCP"), port(udpPortField, "UDP")); }
        catch (IOException e) { log("CONNECT ERROR | " + e.getMessage()); JOptionPane.showMessageDialog(this, e.getMessage(), "Connection error", JOptionPane.ERROR_MESSAGE); }
    }
    public void connectToLocalDemo() { SwingUtilities.invokeLater(this::connect); }
    private int port(JTextField field, String type) throws IOException { try { int p = Integer.parseInt(field.getText().trim()); if (p < 1 || p > 65535) throw new NumberFormatException(); return p; } catch (NumberFormatException e) { throw new IOException(type + " port must be an integer from 1 to 65535."); } }
    private void sendCommand(String command) { try { client.sendCommand(command); } catch (IOException e) { log("COMMAND ERROR | " + e.getMessage()); JOptionPane.showMessageDialog(this, e.getMessage(), "Command error", JOptionPane.WARNING_MESSAGE); } }
    private void updateConnection(boolean connected, String detail) { connectionLabel.setText((connected ? "● Connected: " : "● Disconnected") + (connected ? " " + detail : "")); connectionLabel.setForeground(connected ? Theme.SUCCESS : Theme.DANGER); connectButton.setEnabled(!connected); }
    private void refreshStats() { NetworkStats.Snapshot s = client.stats(); statsLabel.setText("TCP " + s.tcpSent() + "→ / " + s.tcpReceived() + "← · UDP " + s.udpSent() + " sent · simulated " + s.udpSimulatedDrops()); }
    private void log(String text) { onEdt(() -> { logArea.append(String.format("[%tT] %s%n", System.currentTimeMillis(), text)); logArea.setCaretPosition(logArea.getDocument().getLength()); }); }
    private static void onEdt(Runnable r) { if (SwingUtilities.isEventDispatchThread()) r.run(); else SwingUtilities.invokeLater(r); }
}
