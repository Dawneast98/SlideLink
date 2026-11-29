package slidelink.tests;

import slidelink.network.*;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.ServerSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/** Tests core communication using real localhost TCP/UDP sockets without a GUI. */
public final class NetworkIntegrationTest {
    private NetworkIntegrationTest() { }
    public static void main(String[] args) { runOrThrow(); }

    public static void runOrThrow() {
        PresentationServer server = null;
        RemoteClient client = null;
        try {
            int tcpPort = freeTcpPort();
            int udpPort = freeUdpPort();
            while (udpPort == tcpPort) udpPort = freeUdpPort();
            AtomicBoolean serverConnected = new AtomicBoolean();
            AtomicInteger pointerCount = new AtomicInteger();
            CountDownLatch pointerArrived = new CountDownLatch(1);
            server = new PresentationServer(tcpPort, udpPort, new PresentationState(5), new ServerEvents() {
                @Override public void onConnectionChanged(boolean connected, String peer) { serverConnected.set(connected); }
                @Override public void onPointer(long seq, double x, double y) { pointerCount.incrementAndGet(); pointerArrived.countDown(); }
            });
            server.start();
            PresentationServer runningServer = server;

            CountDownLatch connected = new CountDownLatch(1);
            CountDownLatch responses = new CountDownLatch(3); // START, NEXT, SYNC
            AtomicInteger lastSlide = new AtomicInteger();
            client = new RemoteClient(new ClientEvents() {
                @Override public void onConnectionChanged(boolean isConnected, String detail) { if (isConnected) connected.countDown(); }
                @Override public void onStateChanged(PresentationState.Snapshot state) { lastSlide.set(state.slide()); }
                @Override public void onCommandResponse(String action, long ms) { responses.countDown(); }
            });
            client.connect("127.0.0.1", tcpPort, udpPort);
            require(connected.await(2, TimeUnit.SECONDS), "TCP client did not connect");
            client.sendCommand("START");
            client.sendCommand("NEXT");
            client.sendPointer(0.25, 0.75);
            require(pointerArrived.await(2, TimeUnit.SECONDS), "UDP pointer was not received");
            require(lastSlide.get() == 2, "NEXT command did not update slide to 2");

            // Send an old sequence in a real datagram to verify that the server ignores it.
            sendUdp(udpPort, "PTR|1|0.10|0.10");
            waitFor(() -> runningServer.stats().udpOldIgnored() >= 1, 2000, "Old UDP sequence was not ignored");
            client.setSimulatedLossPercent(100);
            long beforeSent = client.stats().udpSent();
            client.sendPointer(0.5, 0.5);
            require(client.stats().udpSimulatedDrops() == 1 && client.stats().udpSent() == beforeSent,
                    "Simulated loss was sent instead of being dropped locally");

            // Reconnect with the same client after an explicit disconnect.
            client.closeConnection();
            waitFor(() -> !serverConnected.get(), 2000, "Server did not observe TCP disconnect");
            client.connect("127.0.0.1", tcpPort, udpPort);
            client.sendCommand("SYNC");
            require(responses.await(2, TimeUnit.SECONDS), "TCP command responses missing after reconnect");
            require(runningServer.stats().tcpReceived() >= 5, "TCP receive statistics were not collected");
            require(pointerCount.get() == 1, "Unexpected UDP pointer acceptance");

            boolean invalidHostRejected = false;
            try (RemoteClient invalid = new RemoteClient(new ClientEvents() { })) { invalid.connect("", tcpPort, udpPort); }
            catch (IOException e) { invalidHostRejected = true; }
            require(invalidHostRejected, "Invalid empty host was not rejected");
            System.out.println("NETWORK_INTEGRATION_TEST: PASS (TCP command/reconnect, UDP pointer/order/loss, input validation)");
        } catch (Exception e) {
            throw new AssertionError("NETWORK_INTEGRATION_TEST: FAIL - " + e.getMessage(), e);
        } finally {
            if (client != null) client.close();
            if (server != null) server.close();
        }
    }

    private static int freeTcpPort() throws IOException { try (ServerSocket socket = new ServerSocket(0)) { return socket.getLocalPort(); } }
    private static int freeUdpPort() throws IOException { try (DatagramSocket socket = new DatagramSocket(0)) { return socket.getLocalPort(); } }
    private static void sendUdp(int port, String message) throws IOException { byte[] b = message.getBytes(StandardCharsets.UTF_8); try (DatagramSocket socket = new DatagramSocket()) { socket.send(new DatagramPacket(b, b.length, InetAddress.getLoopbackAddress(), port)); } }
    private static void waitFor(Check check, long timeoutMs, String message) throws Exception { long until = System.currentTimeMillis() + timeoutMs; while (System.currentTimeMillis() < until) { if (check.ok()) return; Thread.sleep(20); } throw new AssertionError(message); }
    private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
    @FunctionalInterface private interface Check { boolean ok() throws Exception; }
}
