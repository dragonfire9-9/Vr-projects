package dev.zenith.client.event.events;

public final class TickEvent {
    public enum Phase { START, END }
    public final Phase phase;
    public TickEvent(Phase phase) { this.phase = phase; }
}
