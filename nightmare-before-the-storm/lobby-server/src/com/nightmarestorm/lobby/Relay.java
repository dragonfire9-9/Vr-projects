package com.nightmarestorm.lobby;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

/**
 * Byte relay between joining players and a host who may be behind NAT. The relay never parses
 * Minecraft traffic; it only pipes bytes.
 *
 * <ul>
 *   <li>Each lobby gets a public port. Joiners' game clients connect there.</li>
 *   <li>The host keeps one outbound control connection: {@code HOST <code> <hostKey>}.</li>
 *   <li>For each joiner the relay sends {@code OPEN <id>}; the host dials back with
 *       {@code DATA <code> <id> <hostKey>} and the two sockets are spliced.</li>
 * </ul>
 */
public final class Relay implements Lobbies.PortPool {
    private static final Logger LOG = Logger.getLogger("relay");
    private final String bind;
    private final int controlPort, portFrom, portTo;
    private Lobbies lobbies;
    private final Map<String, HostLink> hosts = new ConcurrentHashMap<>();
    private final Map<Integer, ServerSocket> listeners = new ConcurrentHashMap<>();
    private final Map<Long, Pending> pending = new ConcurrentHashMap<>();
    private final Map<String, Set<Socket>> open = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();
    private ServerSocket control;

    private record Pending(String code, Socket joiner) {}
    private static final class HostLink {
        final Socket socket; final PrintWriter out;
        HostLink(Socket s) throws IOException { socket = s; out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8); }
        synchronized void send(String line) { out.println(line); }
    }

    public Relay(String bind, int controlPort, int portFrom, int portTo) {
        this.bind = bind; this.controlPort = controlPort; this.portFrom = portFrom; this.portTo = portTo;
    }

    public void attach(Lobbies l) { lobbies = l; }

    public void start() throws IOException {
        control = new ServerSocket();
        control.bind(new InetSocketAddress(bind, controlPort));
        Thread.ofVirtual().name("relay-control").start(() -> {
            while (!control.isClosed()) {
                try { Socket s = control.accept(); Thread.ofVirtual().start(() -> handleControl(s)); }
                catch (IOException e) { if (!control.isClosed()) LOG.warning("control accept: " + e); }
            }
        });
        timer.scheduleAtFixedRate(() -> hosts.values().forEach(h -> h.send("PING")), 10, 10, TimeUnit.SECONDS);
    }

    public void stop() throws IOException {
        timer.shutdownNow();
        control.close();
        for (ServerSocket s : listeners.values()) s.close();
    }

    public boolean hostConnected(String code) { return hosts.containsKey(code); }

    // ------------------------------------------------------------------ PortPool

    @Override
    public synchronized int allocate(Lobbies.Lobby l) {
        for (int p = portFrom; p <= portTo; p++) {
            if (listeners.containsKey(p)) continue;
            try {
                ServerSocket ss = new ServerSocket();
                ss.setReuseAddress(true);
                ss.bind(new InetSocketAddress(bind, p));
                listeners.put(p, ss);
                String code = l.code;
                Thread.ofVirtual().name("relay-" + code).start(() -> acceptJoiners(code, ss));
                return p;
            } catch (IOException busy) {
                // port taken by something else on this machine: try the next
            }
        }
        return -1;
    }

    @Override
    public synchronized void release(Lobbies.Lobby l) {
        ServerSocket ss = listeners.remove(l.relayPort);
        try { if (ss != null) ss.close(); } catch (IOException ignored) {}
        HostLink h = hosts.remove(l.code);
        if (h != null) closeQuietly(h.socket);
        Set<Socket> socks = open.remove(l.code);
        if (socks != null) socks.forEach(Relay::closeQuietly);
        pending.values().removeIf(p -> { if (p.code.equals(l.code)) { closeQuietly(p.joiner); return true; } return false; });
    }

    // ------------------------------------------------------------------ joiners

    private void acceptJoiners(String code, ServerSocket ss) {
        while (!ss.isClosed()) {
            Socket joiner;
            try { joiner = ss.accept(); } catch (IOException e) { return; }
            HostLink host = hosts.get(code);
            if (host == null) { closeQuietly(joiner); continue; }
            long id = ids.incrementAndGet();
            pending.put(id, new Pending(code, joiner));
            host.send("OPEN " + id);
            timer.schedule(() -> { Pending p = pending.remove(id); if (p != null) closeQuietly(p.joiner); }, 10, TimeUnit.SECONDS);
        }
    }

    // ------------------------------------------------------------------ host side

    private void handleControl(Socket s) {
        try {
            s.setSoTimeout(10_000);
            s.setTcpNoDelay(true);
            InputStream in = s.getInputStream();
            String hello = readLine(in);
            if (hello == null) { closeQuietly(s); return; }
            String[] w = hello.trim().split(" ");
            if (w.length == 3 && w[0].equals("HOST")) {
                if (lobbies.lobbyForHostKey(w[1], w[2]) == null) { s.getOutputStream().write("DENY\n".getBytes()); closeQuietly(s); return; }
                HostLink link = new HostLink(s);
                HostLink old = hosts.put(w[1], link);
                if (old != null) closeQuietly(old.socket);
                link.send("OK");
                s.setSoTimeout(45_000);   // pings every 10 s; three missed replies drop the link
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                try { while (r.readLine() != null) { /* PONG */ } } catch (IOException ignored) {}
                hosts.remove(w[1], link);
                closeQuietly(s);
            } else if (w.length == 4 && w[0].equals("DATA")) {
                if (lobbies.lobbyForHostKey(w[1], w[3]) == null) { closeQuietly(s); return; }
                Pending p = pending.remove(Long.parseLong(w[2]));
                if (p == null || !p.code.equals(w[1])) { closeQuietly(s); return; }
                s.setSoTimeout(0);
                splice(p.code, p.joiner, s);
            } else closeQuietly(s);
        } catch (IOException | NumberFormatException e) {
            closeQuietly(s);
        }
    }

    /** Reads one line byte by byte so no game bytes after the header get buffered away. */
    private static String readLine(InputStream in) throws IOException {
        StringBuilder b = new StringBuilder();
        for (int c; (c = in.read()) != -1; ) {
            if (c == '\n') return b.toString();
            if (b.length() > 200) return null;
            b.append((char) c);
        }
        return null;
    }

    private void splice(String code, Socket a, Socket b) {
        Set<Socket> set = open.computeIfAbsent(code, k -> ConcurrentHashMap.newKeySet());
        set.add(a); set.add(b);
        Runnable done = () -> { closeQuietly(a); closeQuietly(b); set.remove(a); set.remove(b); };
        Thread.ofVirtual().start(() -> { pump(a, b); done.run(); });
        Thread.ofVirtual().start(() -> { pump(b, a); done.run(); });
    }

    private static void pump(Socket from, Socket to) {
        try {
            from.setTcpNoDelay(true);
            InputStream in = from.getInputStream();
            OutputStream out = to.getOutputStream();
            byte[] buf = new byte[16384];
            for (int n; (n = in.read(buf)) != -1; ) { out.write(buf, 0, n); out.flush(); }
        } catch (IOException ignored) {}
    }

    private static void closeQuietly(Socket s) { try { s.close(); } catch (IOException ignored) {} }
}
