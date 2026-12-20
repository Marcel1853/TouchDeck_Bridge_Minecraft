package de.touchdeck.mc;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** What the server allows: bit mask plus minimum cooldown. */
public record Rules(int flags, int cooldownMs) implements CustomPacketPayload {
    public static final String[] NAMES = {"allowChat", "allowCommands", "showPing", "showTps", "showPlayers", "showGear"};
    public static final int CHAT = 1, COMMANDS = 2, PING = 4, TPS = 8, PLAYERS = 16, GEAR = 32;
    public static final Rules ALL = new Rules(63, 0);

    public static final Type<Rules> TYPE = new Type<>(Identifier.fromNamespaceAndPath("touchdeck_mc", "rules"));
    public static final StreamCodec<ByteBuf, Rules> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, Rules::flags, ByteBufCodecs.VAR_INT, Rules::cooldownMs, Rules::new);

    public boolean allows(int bit) { return (flags & bit) != 0; }

    @Override
    public Type<Rules> type() { return TYPE; }
}
