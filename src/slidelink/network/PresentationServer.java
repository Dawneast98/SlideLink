package slidelink.network;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Runs the TCP command server and UDP pointer receiver.
 * Each TCP message is one line, delimited using BufferedReader.readLine.
 */
public final class PresentationServer implements AutoCloseable {
    private final int tcpPort;
    private final int udpPort;
    private final PresentationState state;
    private final ServerEvents events;
    private final NetworkStats stats = new NetworkStats();
    private final ExecutorService workers = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "slidelink-server-worker");
        t.setDaemon(true);
        return t;
    });
    private volatile boolean running;
    private volatile ServerSocket tcpServer;
    private volatile DatagramSocket udpSocket;
    private volatile Socket clientSocket;
    private long lastPointerSequence = -1;

    public PresentationServer(int tcpPort, int udpPort, PresentationState state, ServerEvents events) {
        this.tcpPort = tcpPort;
        this.udpPort = udpPort;
        this.state = state;
        this.events = events;
    }

    public synchronized void start() throws IOException {
        if (running) return;
        try {
            tcpServer = new ServerSocket();
            tcpServer.setReuseAddress(true);
            tcpServer.bind(new InetSocketAddress(tcpPort));
            udpSocket = new DatagramSocket(null);
            udpSocket.setReuseAddress(true);
            udpSocket.bind(new InetSocketAddress(udpPort));
        } catch (BindException e) {
            closeQuietly(tcpServer);
            closeQuietly(udpSocket);
            throw new IOException("Port conflict: TCP " + tcpPort + " or UDP " + udpPort + " is unavailable.", e);
        }
        running = true;
        workers.execute(this::acceptLoop);
        workers.execute(this::udpLoop);
        events.onLog("SERVER | Listening on TCP " + tcpPort + ", UDP " + udpPort);
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket incoming = tcpServer.accept();
                incoming.setTcpNoDelay(true);
                Socket previous = clientSocket;
                if (previous != null) closeQuietly(previous);
                clientSocket = incoming;
                workers.execute(() -> handleClient(incoming));
            } catch (SocketException e) {
                if (running) events.onLog("TCP accept error: " + e.getMessage());
            } catch (IOException e) {
                if (running) events.onLog("TCP accept error: " + e.getMessage());
            }
        }
    }

    private void handleClient(Socket socket) {
        String peer = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
        events.onConnectionChanged(true, peer);
        events.onLog("TCP | Client connected: " + peer);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))) {
            String line;
            while (running && (line = reader.readLine()) != null) {
                stats.tcpReceived.incrementAndGet();
                processTcpLine(line, writer);
            }
        } catch (IOException e) {
            if (running) events.onLog("TCP connection closed: " + e.getMessage());
        } finally {
            if (clientSocket == socket) clientSocket = null;
            events.onConnectionChanged(false, peer);
            closeQuietly(socket);
        }
    }

    private void processTcpLine(String line, BufferedWriter writer) throws IOException {
        String[] parts = line.split("\\|", -1);
        String action = parts[0].trim().toUpperCase();
        String requestId = parts.length > 1 ? parts[1] : "0";
        if ("HELLO".equals(action)) {
            send(writer, "WELCOME|0|" + state.currentSlide() + "|" + state.isPresenting());
            events.onLog("TCP ← HELLO");
            return;
        }
        if (!action.matches("NEXT|PREV|START|END|SYNC")) {
            send(writer, "ERR|" + requestId + "|Unknown command");
            events.onLog("TCP ← Invalid command: " + line);
            return;
        }
        switch (action) {
            case "NEXT" -> state.next();
            case "PREV" -> state.previous();
            case "START" -> state.start();
            case "END" -> state.end();
            default -> { }
        }
        PresentationState.Snapshot snapshot = state.snapshot();
        send(writer, "OK|" + requestId + "|" + action + "|" + snapshot.slide() + "|" + snapshot.presenting());
        events.onLog("TCP ← " + action + " | slide=" + snapshot.slide());
        events.onStateChanged(snapshot);
    }

    private void send(BufferedWriter writer, String message) throws IOException {
        writer.write(message);
        writer.newLine();
        writer.flush();
        stats.tcpSent.incrementAndGet();
        events.onLog("TCP → " + message);
    }

    private void udpLoop() {
        byte[] buffer = new byte[256];
        while (running) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                udpSocket.receive(packet);
                stats.udpReceived.incrementAndGet();
                String message = new String(packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.UTF_8);
                processPointer(message);
            } catch (SocketException e) {
                if (running) events.onLog("UDP receive error: " + e.getMessage());
            } catch (IOException e) {
                if (running) events.onLog("UDP receive error: " + e.getMessage());
            }
        }
    }

    private synchronized void processPointer(String message) {
        // PTR|sequence|0-1 X|0-1 Y. Only the latest UDP coordinate is useful.
        String[] parts = message.split("\\|");
        if (parts.length != 4 || !"PTR".equals(parts[0])) {
            events.onLog("UDP ← Invalid datagram: " + message);
            return;
        }
        try {
            long sequence = Long.parseLong(parts[1]);
            double x = Double.parseDouble(parts[2]);
            double y = Double.parseDouble(parts[3]);
            if (x < 0 || x > 1 || y < 0 || y > 1) throw new NumberFormatException("Coordinate out of range");
            if (sequence <= lastPointerSequence) {
                stats.udpOldIgnored.incrementAndGet();
                events.onLog("UDP ← Ignored old coordinate (seq=" + sequence + ")");
                return;
            }
            lastPointerSequence = sequence;
            stats.udpAccepted.incrementAndGet();
            events.onPointer(sequence, x, y);
        } catch (NumberFormatException e) {
            events.onLog("UDP ← Invalid coordinate format: " + message);
        }
    }

    public NetworkStats.Snapshot stats() { return stats.snapshot(); }
    public boolean hasClient() { return clientSocket != null && clientSocket.isConnected() && !clientSocket.isClosed(); }
    public int tcpPort() { return tcpPort; }
    public int udpPort() { return udpPort; }

    @Override public synchronized void close() {
        running = false;
        closeQuietly(clientSocket);
        closeQuietly(tcpServer);
        closeQuietly(udpSocket);
        workers.shutdownNow();
        events.onLog("SERVER | Shut down");
    }

    private static void closeQuietly(Closeable closeable) {
        if (closeable != null) try { closeable.close(); } catch (IOException ignored) { }
    }
}
