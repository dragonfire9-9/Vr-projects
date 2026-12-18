package dev.zenith.client.event;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Lightweight synchronous event bus. Handlers run on the thread that posts the event, which
 * is the client thread for every event the client dispatches.
 */
public final class EventBus {
    private final Map<Class<?>, List<Consumer<?>>> handlers = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    public <T> void subscribe(Class<T> type, Consumer<T> handler) {
        handlers.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(handler);
    }

    @SuppressWarnings("unchecked")
    public <T> void unsubscribe(Class<T> type, Consumer<T> handler) {
        List<Consumer<?>> list = handlers.get(type);
        if (list != null) list.remove(handler);
    }

    @SuppressWarnings("unchecked")
    public <T> T post(T event) {
        List<Consumer<?>> list = handlers.get(event.getClass());
        if (list == null) return event;
        for (Consumer<?> c : list) {
            try {
                ((Consumer<T>) c).accept(event);
            } catch (Throwable t) {
                dev.zenith.client.ZenithClient.LOG.error("event handler threw for {}", event.getClass().getSimpleName(), t);
            }
        }
        return event;
    }

    public void clear() { handlers.clear(); }
}
