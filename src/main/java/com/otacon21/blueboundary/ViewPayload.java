package com.otacon21.blueboundary;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Activa o desactiva en el cliente la vista de todas las líneas sin llevar el lápiz (/bb view). */
public record ViewPayload(boolean enabled) implements CustomPacketPayload {
    public static final Type<ViewPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(BlueBoundary.MODID, "view"));

    public static final StreamCodec<FriendlyByteBuf, ViewPayload> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeBoolean(p.enabled), buf -> new ViewPayload(buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
