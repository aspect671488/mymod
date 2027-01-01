package ru.rnc;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class Net {
    public record OpenMenu() implements CustomPacketPayload {
        public static final Type<OpenMenu> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("rnc", "open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenMenu> CODEC = StreamCodec.unit(new OpenMenu());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Choose(int race, int job) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("rnc", "choose"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Choose> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Choose::race,
                ByteBufCodecs.VAR_INT, Choose::job,
                Choose::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
