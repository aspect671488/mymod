package ru.rnc;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class Net {
    private static ResourceLocation id(String s) { return ResourceLocation.fromNamespaceAndPath("rnc", s); }

    // сервер -> клиент: открыть меню выбора (choose) или дерево навыков
    public record Open(boolean choose, int role, int skills) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(id("open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Open::choose, ByteBufCodecs.VAR_INT, Open::role,
                ByteBufCodecs.VAR_INT, Open::skills, Open::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    // клиент -> сервер: 0 выбрать роль, 1 изучить навык, 2 применить способность, 3 открыть дерево
    public record Act(int kind, int value) implements CustomPacketPayload {
        public static final Type<Act> TYPE = new Type<>(id("act"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Act> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Act::kind, ByteBufCodecs.VAR_INT, Act::value, Act::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
