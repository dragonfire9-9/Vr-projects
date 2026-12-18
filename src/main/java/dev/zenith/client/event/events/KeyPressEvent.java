package dev.zenith.client.event.events;

public final class KeyPressEvent {
    public final int key, scancode, action, modifiers;
    public KeyPressEvent(int key, int scancode, int action, int modifiers) {
        this.key = key; this.scancode = scancode; this.action = action; this.modifiers = modifiers;
    }
}
