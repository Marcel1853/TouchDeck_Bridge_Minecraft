package de.touchdeck.mc;

import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import com.sun.management.OperatingSystemMXBean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.util.ArrayDeque;
import java.util.Arrays;

@Mod(value = "touchdeck_mc", dist = Dist.CLIENT)
public class TouchDeckClient {
    private static final ArrayDeque<long[]> TIMES = new ArrayDeque<>(); // {nanoseconds, game time}
    private static volatile Rules rules = Rules.ALL;
    private final Bridge bridge = new Bridge(TouchDeckClient::deny, TouchDeckClient::gap, TouchDeckClient::deliver);
    private String running = "";
    private int ticks;
    private long joined;

    public TouchDeckClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(RegisterClientPayloadHandlersEvent.class,
                e -> e.register(Rules.TYPE, (payload, context) -> rules = payload));
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> rules = Rules.ALL);
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> tick());
    }

    /** Starts or stops the connection when the settings have changed. */
    private void connect() {
        boolean enabled = ClientConfig.ENABLED.get();
        String address = ClientConfig.ADDRESS.get().strip();
        int port = ClientConfig.PORT.get();
        String password = ClientConfig.PASSWORD.get();
        String wanted = enabled + "|" + address + "|" + port + "|" + password;
        if (wanted.equals(running)) return;
        running = wanted;
        bridge.stop();
        if (!enabled) return;
        try {
            bridge.start(address, port, password);
        } catch (IOException e) {
            LogUtils.getLogger().warn("TouchDeck: {}:{} - {}", address, port, e.getMessage());
        }
    }

    /** Reason for the refusal, or null. */
    private static String deny(boolean command, String text) {
        if (command) {
            if (!rules.allows(Rules.COMMANDS)) return "server";
            if (!ClientConfig.COMMANDS.get()) return "off";
            String name = text.split(" ", 2)[0];
            boolean blocked = Arrays.stream(ClientConfig.BLOCKED.get().split(","))
                    .map(c -> c.strip().replaceFirst("^/", "")).anyMatch(name::equalsIgnoreCase);
            return blocked ? "blocked" : null;
        }
        if (!rules.allows(Rules.CHAT)) return "server";
        return ClientConfig.CHAT.get() ? null : "off";
    }

    private static long gap() {
        return Math.max(rules.cooldownMs(), (long) (ClientConfig.COOLDOWN.get() * 1000));
    }

    private static void deliver(boolean command, String text) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.getConnection() == null) return;
            if (command) mc.getConnection().sendCommand(text);
            else mc.getConnection().sendChat(text);
        });
    }

    public static void onServerTime() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        TIMES.addLast(new long[]{System.nanoTime(), mc.level.getGameTime()});
        while (TIMES.size() > 6) TIMES.removeFirst();
    }

    /** Server TPS estimated from the time packets, -1 = not known yet. */
    private static double estimatedTps() {
        if (TIMES.size() < 3) return -1;
        long[] a = TIMES.getFirst(), b = TIMES.getLast();
        double seconds = (b[0] - a[0]) / 1e9;
        if (seconds <= 0 || b[1] < a[1]) return -1;
        double silent = (System.nanoTime() - b[0]) / 1e9;
        if (silent > 3) seconds += silent;
        return (b[1] - a[1]) / seconds;
    }

    private void tick() {
        if (!ClientConfig.SPEC.isLoaded()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            TIMES.clear();
            joined = 0;
        } else if (joined == 0) {
            joined = System.currentTimeMillis();
        }
        if (++ticks % ClientConfig.UPDATE_TICKS.get() != 0) return;
        connect();
        if (!bridge.connected()) return;

        JsonObject s = new JsonObject();
        s.addProperty("type", "state");
        if (ClientConfig.PERFORMANCE.get()) {
            s.addProperty("fps", mc.getFps());
            Runtime rt = Runtime.getRuntime();
            s.addProperty("ramUsed", (rt.totalMemory() - rt.freeMemory()) >> 20);
            s.addProperty("ramMax", rt.maxMemory() >> 20);
            if (ManagementFactory.getOperatingSystemMXBean() instanceof OperatingSystemMXBean os) {
                s.addProperty("cpu", Math.round(Math.max(0, os.getProcessCpuLoad()) * 100));
            }
        }
        LocalPlayer player = mc.player;
        boolean inGame = mc.level != null && player != null && mc.getConnection() != null;
        s.addProperty("inGame", inGame);
        if (inGame) world(mc, player, s);
        bridge.send(s.toString());
    }

    private void world(Minecraft mc, LocalPlayer player, JsonObject s) {
        var integrated = mc.getSingleplayerServer();
        var data = mc.getCurrentServer();
        var connection = mc.getConnection();
        s.addProperty("singleplayer", integrated != null);
        if (integrated == null && data != null) {
            if (ClientConfig.SERVER_NAME.get()) s.addProperty("server", data.name);
            if (ClientConfig.SERVER_ADDRESS.get()) s.addProperty("address", data.ip);
        }
        if (ClientConfig.PLAYERS.get() && rules.allows(Rules.PLAYERS)) {
            s.addProperty("players", connection.getListedOnlinePlayers().size());
        }
        var info = connection.getPlayerInfo(player.getUUID());
        if (info != null && ClientConfig.PING.get() && rules.allows(Rules.PING)) s.addProperty("ping", info.getLatency());
        if (ClientConfig.TPS.get() && rules.allows(Rules.TPS)) {
            if (integrated != null) {
                long[] times = integrated.getTickTimesNanos();
                double mspt = Arrays.stream(times).average().orElse(0) / 1e6;
                s.addProperty("tps", Math.min(integrated.tickRateManager().tickrate(), 1000 / Math.max(mspt, 0.001)));
                s.addProperty("tpsExact", true);
            } else {
                double tps = estimatedTps();
                if (tps >= 0) s.addProperty("tps", Math.min(tps, mc.level.tickRateManager().tickrate()));
            }
        }
        if (ClientConfig.TIME.get()) {
            long clock = mc.level.getOverworldClockTime();
            s.addProperty("day", clock / 24000);
            s.addProperty("time", clock % 24000);
            s.addProperty("session", (System.currentTimeMillis() - joined) / 1000);
        }
        if (ClientConfig.GEAR.get() && rules.allows(Rules.GEAR)) {
            s.addProperty("freeSlots", player.getInventory().getNonEquipmentItems().stream().filter(ItemStack::isEmpty).count());
            s.addProperty("held", durability(player.getMainHandItem()));
            int armor = -1;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                int d = durability(player.getItemBySlot(slot));
                if (d >= 0 && (armor < 0 || d < armor)) armor = d;
            }
            s.addProperty("armor", armor);
        }
    }

    private static int durability(ItemStack item) {
        if (item.isEmpty() || !item.isDamageableItem()) return -1;
        return 100 * (item.getMaxDamage() - item.getDamageValue()) / item.getMaxDamage();
    }
}
