package slidelink.network;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/** Remote client that sends TCP commands and UDP pointer coordinates. */
public final class RemoteClient implements AutoCloseable {
    private final ClientEvents events;
    private final NetworkStats stats = new NetworkStats();
    private final AtomicLong commandSequence = new AtomicLong();
    private final AtomicLong pointerSequence = new AtomicLong();
    private final Map<Long, Long> requestStarts = new ConcurrentHashMap<>();
    private final ExecutorService readerWorker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "slidelink-client-reader");
        t.setDaemon(true);
        return t;
    });
    private volatile Socket socket;
    private volatile DatagramSocket udpSocket;
    private volatile BufferedWriter writer;
    private volatile InetAddress serverAddress;
    private volatile int udpPort;
    private volatile boolean connected;
    private volatile int simulatedLossPercent;

    public RemoteClient(ClientEvents events) { this.events = events; }

    public synchronized void connect(String host, int tcpPort, int udpPort) throws IOException {
        closeConnection();
        if (host == null || host.isBlank()) throw new IOException("Enter a server address.");
        try {
            serverAddress = InetAddress.getByName(host.trim());
            socket = new Socket();
            socket.connect(new InetSocketAddress(serverAddress, tcpPort), 3000);
            socket.setTcpNoDelay(true);
            udpSocket = new DatagramSocket();
            this.udpPort = udpPort;
            writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            connected = true;
            events.onConnectionChanged(true, serverAddress.getHostAddress() + ":" + tcpPort);
            events.onLog("CLIENT | TCP connected: " + serverAddress.getHostAddress() + ":" + tcpPort);
            readerWorker.execute(this::readLoop);
            sendRaw("HELLO|0|SlideLinkRemote");
        } catch (IOException e) {
            closeConnection();
            throw new IOException("TCP connection failed: " + e.getMessage(), e);
        }
    }

    public synchronized void sendCommand(String action) throws IOException {
        if (!connected || writer == null) throw new IOException("Connect to the server first.");
        long id = commandSequence.incrementAndGet();
        requestStarts.put(id, System.nanoTime());
        sendRaw(action.toUpperCase() + "|" + id);
    }

    private synchronized void sendRaw(String message) throws IOException {
        if (writer == null) throw new IOException("The connection is closed.");
        writer.write(message);
        writer.newLine();
        writer.flush();
        stats.tcpSent.incrementAndGet();
        events.onLog("TCP → " + message);
    }

    private void readLoop() {
        Socket current = socket;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(current.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while (connected && (line = reader.readLine()) != null) {
                stats.tcpReceived.incrementAndGet();
                processResponse(line);
            }
        } catch (IOException e) {
            if (connected) events.onLog("TCP receive error: " + e.getMessage());
        } finally {
            if (socket == current) closeConnection();
        }
    }

    private void processResponse(String line) {
        events.onLog("TCP ← " + line);
        String[] parts = line.split("\\|");
        try {
            if (parts.length >= 4 && "WELCOME".equals(parts[0])) {
                events.onStateChanged(new PresentationState.Snapshot(Integer.parseInt(parts[2]), Boolean.parseBoolean(parts[3]), 5));
            } else if (parts.length >= 5 && "OK".equals(parts[0])) {
                long id = Long.parseLong(parts[1]);
                Long began = requestStarts.remove(id);
                long elapsedMs = began == null ? -1 : (System.nanoTime() - began) / 1_000_000;
                events.onStateChanged(new PresentationState.Snapshot(Integer.parseInt(parts[3]), Boolean.parseBoolean(parts[4]), 5));
                events.onCommandResponse(parts[2], elapsedMs);
            } else if (parts.length >= 3 && "ERR".equals(parts[0])) {
                events.onLog("Server error: " + parts[2]);
            }
        } catch (IllegalArgumentException e) {
            events.onLog("Invalid TCP response: " + line);
        }
    }

    public void sendPointer(double x, double y) {
        if (!connected || udpSocket == null || serverAddress == null) return;
        long seq = pointerSequence.incrementAndGet();
        if (Math.random() * 100 < simulatedLossPercent) {
            stats.udpSimulatedDrops.incrementAndGet();
            events.onLog("UDP × Simulated loss (seq=" + seq + ")");
            return;
        }
        String message = "PTR|" + seq + "|" + String.format(java.util.Locale.US, "%.4f", x)
                + "|" + String.format(java.util.Locale.US, "%.4f", y);
        byte[] data = message.getBytes(StandardCharsets.UTF_8);
        try {
            udpSocket.send(new DatagramPacket(data, data.length, serverAddress, udpPort));
            stats.udpSent.incrementAndGet();
        } catch (IOException e) {
            events.onLog("UDP send error: " + e.getMessage());
        }
    }

    public void setSimulatedLossPercent(int percent) { simulatedLossPercent = Math.max(0, Math.min(100, percent)); }
    public int simulatedLossPercent() { return simulatedLossPercent; }
    public boolean isConnected() { return connected; }
    public NetworkStats.Snapshot stats() { return stats.snapshot(); }

    public synchronized void closeConnection() {
        boolean wasConnected = connected;
        connected = false;
        closeQuietly(writer);
        closeQuietly(socket);
        if (udpSocket != null) udpSocket.close();
        writer = null;
        socket = null;
        udpSocket = null;
        requestStarts.clear();
        if (wasConnected) events.onConnectionChanged(false, "Disconnected");
    }

    @Override public void close() {
        closeConnection();
        readerWorker.shutdownNow();
    }

    private static void closeQuietly(Closeable closeable) {
        if (closeable != null) try { closeable.close(); } catch (IOException ignored) { }
    }
}
