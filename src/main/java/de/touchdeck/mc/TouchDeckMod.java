package de.touchdeck.mc;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Common part (server and client): only the server rules, no TouchDeck connection. */
@Mod("touchdeck_mc")
public class TouchDeckMod {
    private static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue[] ALLOW = new ModConfigSpec.BooleanValue[Rules.NAMES.length];
    private static final ModConfigSpec.DoubleValue COOLDOWN;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Server rules for players using TouchDeck Bridge / Server-Regeln für Spieler").push("server");
        for (int i = 0; i < ALLOW.length; i++) {
            ALLOW[i] = b.translation("touchdeck_mc.configuration." + Rules.NAMES[i]).define(Rules.NAMES[i], true);
        }
        COOLDOWN = b.translation("touchdeck_mc.configuration.minCooldown").defineInRange("minCooldown", 1.5, 1.5, 60.0);
        b.pop();
        SPEC = b.build();
    }

    public TouchDeckMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.LOCAL, SPEC, "touchdeck_mc-common.toml");
        // Optional: players and servers without the mod keep working.
        modBus.addListener(RegisterPayloadHandlersEvent.class,
                e -> e.registrar("1").optional().playToClient(Rules.TYPE, Rules.CODEC));
        modBus.addListener(ModConfigEvent.Reloading.class, e -> {
            var server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) server.execute(() -> server.getPlayerList().getPlayers().forEach(TouchDeckMod::sendRules));
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player) sendRules(player);
        });
    }

    private static void sendRules(ServerPlayer player) {
        if (!player.connection.hasChannel(Rules.TYPE.id())) return;
        int flags = 0;
        for (int i = 0; i < ALLOW.length; i++) if (ALLOW[i].get()) flags |= 1 << i;
        PacketDistributor.sendToPlayer(player, new Rules(flags, (int) (COOLDOWN.get() * 1000)));
    }
}
