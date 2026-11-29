package slidelink.network;

public interface ClientEvents {
    default void onLog(String message) { }
    default void onConnectionChanged(boolean connected, String detail) { }
    default void onStateChanged(PresentationState.Snapshot state) { }
    default void onCommandResponse(String action, long milliseconds) { }
}
