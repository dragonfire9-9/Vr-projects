package dev.zenith.client;

import dev.zenith.client.event.Cancellable;
import dev.zenith.client.event.EventBus;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class EventBusTest {
    static class E {}
    static class C extends Cancellable {}

    @Test void dispatches() {
        EventBus b = new EventBus();
        AtomicInteger n = new AtomicInteger();
        b.subscribe(E.class, e -> n.incrementAndGet());
        b.post(new E());
        b.post(new E());
        assertEquals(2, n.get());
    }

    @Test void cancellable() {
        EventBus b = new EventBus();
        b.subscribe(C.class, Cancellable::cancel);
        C c = new C();
        b.post(c);
        assertTrue(c.isCancelled());
    }

    @Test void unsubscribe() {
        EventBus b = new EventBus();
        AtomicInteger n = new AtomicInteger();
        java.util.function.Consumer<E> h = e -> n.incrementAndGet();
        b.subscribe(E.class, h);
        b.post(new E());
        b.unsubscribe(E.class, h);
        b.post(new E());
        assertEquals(1, n.get());
    }
}
