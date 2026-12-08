package com.nightmarestorm.client.lobby;

import com.nightmarestorm.NightmareStorm;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runs on the hosting player's machine. Keeps one outbound control link to the lobby relay and,
 * for each joiner the relay announces, dials back a data link and splices it onto the locally
 * published game server. Everything is outbound, so the host needs no port forwarding. The relay
 * only moves bytes; the game itself is simulated by the host's own integrated server.
 */
public final class HostAgent {
    private final String relayHost;
    private final int controlPort;
    private final String code;
    private final String hostKey;
    private final int localPort;
    private final Set<Socket> sockets = ConcurrentHashMap.newKeySet();
    private volatile boolean running = true;
    private volatile boolean linked;
    private volatile Socket control;

    public HostAgent(String relayHost, int controlPort, String code, String hostKey, int localPort) {
        this.relayHost = relayHost;
        this.controlPort = controlPort;
        this.code = code;
        this.hostKey = hostKey;
        this.localPort = localPort;
        Thread.ofVirtual().name("nightmare-host-agent").start(this::run);
    }

    public boolean linked() { return linked; }
    public int localPort() { return localPort; }

    /** Keeps the control link up, reconnecting with backoff if the relay drops it. */
    private void run() {
        long backoff = 1000;
        while (running) {
            try (Socket s = new Socket()) {
                s.connect(new InetSocketAddress(relayHost, controlPort), 5000);
                s.setTcpNoDelay(true);
                s.setSoTimeout(60_000);   // the relay pings every 10 s
                control = s;
                OutputStream out = s.getOutputStream();
                InputStream in = s.getInputStream();
                out.write(("HOST " + code + " " + hostKey + "\n").getBytes(StandardCharsets.UTF_8));
                out.flush();
                String hello = readLine(in);
                if (!"OK".equals(hello)) {
                    NightmareStorm.LOG.warn("Lobby relay refused the host link for {}: {}", code, hello);
                    if ("DENY".equals(hello)) { running = false; break; }
                    throw new IOException("no OK");
                }
                linked = true;
                backoff = 1000;
                for (String line; running && (line = readLine(in)) != null; ) {
                    if (line.equals("PING")) { synchronized (out) { out.write("PONG\n".getBytes(StandardCharsets.UTF_8)); out.flush(); } }
                    else if (line.startsWith("OPEN ")) { String id = line.substring(5).trim(); Thread.ofVirtual().start(() -> open(id)); }
                }
            } catch (IOException e) {
                if (running) NightmareStorm.LOG.info("Lobby relay link lost ({}), retrying", e.getMessage());
            } finally {
                linked = false;
                control = null;
            }
            if (!running) break;
            try { Thread.sleep(backoff); } catch (InterruptedException e) { break; }
            backoff = Math.min(15_000, backoff * 2);
        }
    }

    private void open(String id) {
        Socket data = new Socket(), local = new Socket();
        try {
            data.connect(new InetSocketAddress(relayHost, controlPort), 5000);
            data.setTcpNoDelay(true);
            data.getOutputStream().write(("DATA " + code + " " + id + " " + hostKey + "\n").getBytes(StandardCharsets.UTF_8));
            data.getOutputStream().flush();
            local.connect(new InetSocketAddress("127.0.0.1", localPort), 5000);
            local.setTcpNoDelay(true);
        } catch (IOException e) {
            close(data); close(local);
            return;
        }
        sockets.add(data); sockets.add(local);
        Runnable done = () -> { close(data); close(local); sockets.remove(data); sockets.remove(local); };
        Thread.ofVirtual().start(() -> { pump(data, local); done.run(); });
        Thread.ofVirtual().start(() -> { pump(local, data); done.run(); });
    }

    public void stop() {
        running = false;
        Socket c = control;
        if (c != null) close(c);
        sockets.forEach(HostAgent::close);
        sockets.clear();
    }

    private static void pump(Socket from, Socket to) {
        try {
            InputStream in = from.getInputStream();
            OutputStream out = to.getOutputStream();
            byte[] buf = new byte[16384];
            for (int n; (n = in.read(buf)) != -1; ) { out.write(buf, 0, n); out.flush(); }
        } catch (IOException ignored) {}
    }

    private static String readLine(InputStream in) throws IOException {
        StringBuilder b = new StringBuilder();
        for (int c; (c = in.read()) != -1; ) {
            if (c == '\n') return b.toString().trim();
            if (b.length() > 200) throw new IOException("line too long");
            b.append((char) c);
        }
        return null;
    }

    private static void close(Socket s) { try { s.close(); } catch (IOException ignored) {} }
}
