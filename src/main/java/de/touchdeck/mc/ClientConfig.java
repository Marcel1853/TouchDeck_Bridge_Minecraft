package de.touchdeck.mc;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Player settings (in game: Mods › TouchDeck Bridge › Config). */
final class ClientConfig {
    static final ModConfigSpec SPEC;
    static final ModConfigSpec.ConfigValue<String> ADDRESS, PASSWORD, BLOCKED;
    static final ModConfigSpec.IntValue PORT, UPDATE_TICKS;
    static final ModConfigSpec.DoubleValue COOLDOWN;
    static final ModConfigSpec.BooleanValue ENABLED, CHAT, COMMANDS, SERVER_NAME, SERVER_ADDRESS,
            PING, TPS, PLAYERS, PERFORMANCE, GEAR, TIME;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        section(b, "connection");
        ENABLED = bool(b, "enabled");
        ADDRESS = text(b, "address", "127.0.0.1");
        PORT = t(b, "port").defineInRange("port", Bridge.PORT, 1024, 65535);
        PASSWORD = text(b, "password", "");
        b.pop();
        section(b, "actions");
        CHAT = bool(b, "allowChat");
        COMMANDS = bool(b, "allowCommands");
        COOLDOWN = t(b, "cooldown").defineInRange("cooldown", 1.5, 1.5, 60.0);
        BLOCKED = text(b, "blockedCommands", "");
        b.pop();
        section(b, "display");
        UPDATE_TICKS = t(b, "updateTicks").defineInRange("updateTicks", 10, 5, 100);
        SERVER_NAME = bool(b, "showServerName");
        SERVER_ADDRESS = bool(b, "showAddress");
        PING = bool(b, "showPing");
        TPS = bool(b, "showTps");
        PLAYERS = bool(b, "showPlayers");
        PERFORMANCE = bool(b, "showPerformance");
        GEAR = bool(b, "showGear");
        TIME = bool(b, "showTime");
        b.pop();
        SPEC = b.build();
    }

    private static void section(ModConfigSpec.Builder b, String key) {
        t(b, key).push(key);
    }

    private static ModConfigSpec.Builder t(ModConfigSpec.Builder b, String key) {
        return b.translation("touchdeck_mc.configuration." + key);
    }

    private static ModConfigSpec.BooleanValue bool(ModConfigSpec.Builder b, String key) {
        return t(b, key).define(key, true);
    }

    private static ModConfigSpec.ConfigValue<String> text(ModConfigSpec.Builder b, String key, String value) {
        return t(b, key).define(key, value);
    }
}
