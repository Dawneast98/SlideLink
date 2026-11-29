package slidelink.network;

/** Network code is independent of Swing; the UI dispatches callbacks to the EDT. */
public interface ServerEvents {
    default void onLog(String message) { }
    default void onConnectionChanged(boolean connected, String peer) { }
    default void onStateChanged(PresentationState.Snapshot state) { }
    default void onPointer(long sequence, double x, double y) { }
}
