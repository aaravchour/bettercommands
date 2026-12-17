package com.ravistarr.bettercommands.attribute;

import com.ravistarr.bettercommands.BetterCommandsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.LinkedHashMap;
import java.util.Map;

/** Server → client: the attribute limits in force, so client prediction matches the server. */
public record AttributeLimitsPayload(Map<Identifier, AttributeRange> limits) implements CustomPacketPayload {
    public static final Type<AttributeLimitsPayload> TYPE =
        new Type<>(Identifier.fromNamespaceAndPath(BetterCommandsMod.MOD_ID, "attribute_limits"));

    /** More entries than any real registry has; guards against a hostile packet. */
    private static final int MAX_ENTRIES = 4096;

    public static final StreamCodec<RegistryFriendlyByteBuf, AttributeLimitsPayload> CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeVarInt(payload.limits.size());
            payload.limits.forEach((id, range) -> {
                buf.writeIdentifier(id);
                buf.writeDouble(range.min());
                buf.writeDouble(range.max());
            });
        },
        buf -> {
            int size = buf.readVarInt();
            if (size < 0 || size > MAX_ENTRIES) {
                throw new IllegalArgumentException("Too many attribute limits: " + size);
            }
            Map<Identifier, AttributeRange> limits = new LinkedHashMap<>();
            for (int i = 0; i < size; i++) {
                Identifier id = buf.readIdentifier();
                double min = buf.readDouble();
                double max = buf.readDouble();
                if (Double.isFinite(min) && Double.isFinite(max) && min <= max) {
                    limits.put(id, new AttributeRange(min, max));
                }
            }
            return new AttributeLimitsPayload(limits);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
