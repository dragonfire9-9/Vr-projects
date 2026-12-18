package dev.zenith.client.event;

public abstract class Cancellable {
    private boolean cancelled;
    public boolean isCancelled() { return cancelled; }
    public void setCancelled(boolean c) { this.cancelled = c; }
    public void cancel() { this.cancelled = true; }
}
