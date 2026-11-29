package slidelink.network;

import java.util.concurrent.atomic.AtomicLong;

/** Counters read periodically by the statistics panel. */
public final class NetworkStats {
    public final AtomicLong tcpSent = new AtomicLong();
    public final AtomicLong tcpReceived = new AtomicLong();
    public final AtomicLong udpSent = new AtomicLong();
    public final AtomicLong udpReceived = new AtomicLong();
    public final AtomicLong udpAccepted = new AtomicLong();
    public final AtomicLong udpOldIgnored = new AtomicLong();
    public final AtomicLong udpSimulatedDrops = new AtomicLong();

    public Snapshot snapshot() {
        return new Snapshot(tcpSent.get(), tcpReceived.get(), udpSent.get(), udpReceived.get(),
                udpAccepted.get(), udpOldIgnored.get(), udpSimulatedDrops.get());
    }

    public record Snapshot(long tcpSent, long tcpReceived, long udpSent, long udpReceived,
                           long udpAccepted, long udpOldIgnored, long udpSimulatedDrops) { }
}
