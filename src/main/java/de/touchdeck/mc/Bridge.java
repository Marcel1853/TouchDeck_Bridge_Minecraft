package de.touchdeck.mc;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.LongSupplier;

/**
 * Small TCP server without any Minecraft classes.
 * First line "TDMC 2 [password]", then "<id> chat|cmd <text>". Answers and state are JSON lines.
 */
public final class Bridge {
    public static final int PORT = 34210;
    static final long SAME_GAP = 5000;

    private final BiConsumer<Boolean, String> sink; // (isCommand, text)
    private final BiFunction<Boolean, String, String> deny;
    private final LongSupplier gap;
    private volatile Writer out;
    private volatile Socket client;
    private volatile String password = "";
    private long lastSend = -SAME_GAP;
    private String lastText = "";
    private ServerSocket server;
    private Thread acceptor;

    public Bridge(BiFunction<Boolean, String, String> deny, LongSupplier gap, BiConsumer<Boolean, String> sink) {
        this.deny = deny;
        this.gap = gap;
        this.sink = sink;
    }

    public int start(String address, int port, String password) throws IOException {
        InetAddress ip = InetAddress.getByName(address);
        // Outside this PC only with a password.
        if (!ip.isLoopbackAddress() && password.length() < 12) {
            throw new IOException("Password with at least 12 characters required / Passwort mit mindestens 12 Zeichen nötig");
        }
        this.password = password;
        ServerSocket opened = new ServerSocket();
        opened.setReuseAddress(true); // otherwise a restart blocks the port for a moment
        opened.bind(new InetSocketAddress(ip, port), 4);
        server = opened;
        acceptor = new Thread(() -> accept(opened), "TouchDeck-Bridge");
        acceptor.setDaemon(true);
        acceptor.start();
        return opened.getLocalPort();
    }

    public void stop() {
        try {
            if (server != null) server.close();
            if (client != null) client.close();
            // The port is only really free once the thread has ended.
            if (acceptor != null) acceptor.join(1000);
        } catch (IOException | InterruptedException ignored) {
        }
        out = null;
    }

    private void accept(ServerSocket opened) {
        while (!opened.isClosed()) {
            try {
                Socket s = opened.accept();
                Thread t = new Thread(() -> serve(s), "TouchDeck-Client");
                t.setDaemon(true);
                t.start();
            } catch (IOException ignored) {
            }
        }
    }

    private void serve(Socket s) {
        Writer w = null;
        try (s) {
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            // Anything else (e.g. a browser with "POST /") is disconnected at once.
            s.setSoTimeout(5000);
            String hello = readLine(in);
            if (hello == null || !(hello.equals("TDMC 2") || hello.startsWith("TDMC 2 "))) return;
            w = new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8);
            String given = hello.length() > 7 ? hello.substring(7) : "";
            if (!password.isEmpty() && !MessageDigest.isEqual(given.getBytes(StandardCharsets.UTF_8),
                    password.getBytes(StandardCharsets.UTF_8))) {
                w.write("{\"type\":\"denied\"}\n");
                w.flush();
                return;
            }
            s.setSoTimeout(0);
            client = s;
            out = w;
            for (String line; (line = readLine(in)) != null; ) handle(line);
        } catch (IOException ignored) {
        } finally {
            synchronized (this) { if (out == w) out = null; }
        }
    }

    private static String readLine(BufferedReader in) throws IOException {
        StringBuilder b = new StringBuilder();
        for (int c; (c = in.read()) != -1; ) {
            if (c == '\n') return b.toString();
            if (b.length() >= 1024) return null;
            b.append((char) c);
        }
        return null;
    }

    private void handle(String line) {
        String[] p = line.split(" ", 3);
        if (p.length < 3 || !p[0].matches("\\d{1,9}")) return;
        String code = check(p[1], p[2], System.nanoTime() / 1_000_000);
        send("{\"type\":\"ack\",\"id\":" + p[0] + ",\"code\":\"" + code + "\"}");
    }

    /** Fair play rules: one press = one message, with a cooldown. */
    synchronized String check(String kind, String text, long now) {
        boolean command = kind.equals("cmd");
        if (!command && !kind.equals("chat")) return "bad";
        text = text.replaceAll("\\p{Cntrl}|§", "").strip();
        if (command) text = text.replaceFirst("^/+", "");
        else if (text.startsWith("/")) return "slash";
        if (text.isEmpty() || text.length() > 256) return "length";
        String key = kind + text;
        String reason = deny.apply(command, text);
        if (reason != null) return reason;
        if (now - lastSend < gap.getAsLong() || (key.equals(lastText) && now - lastSend < SAME_GAP)) return "cooldown";
        lastSend = now;
        lastText = key;
        sink.accept(command, text);
        return "ok";
    }

    public synchronized void send(String json) {
        Writer w = out;
        if (w == null) return;
        try {
            w.write(json + "\n");
            w.flush();
        } catch (IOException e) {
            out = null;
        }
    }

    public boolean connected() { return out != null; }
}
