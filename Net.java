package com.b2;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

final class Net {
    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> make(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("b2bomber", name));
    }

    record Drop() implements CustomPacketPayload {
        static final Type<Drop> TYPE = make("drop");
        static final StreamCodec<RegistryFriendlyByteBuf, Drop> CODEC = StreamCodec.unit(new Drop());
        public Type<Drop> type() { return TYPE; }
    }

    record Blast(double x, double y, double z) implements CustomPacketPayload {
        static final Type<Blast> TYPE = make("blast");
        static final StreamCodec<RegistryFriendlyByteBuf, Blast> CODEC = StreamCodec.of(
                (b, p) -> { b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z); },
                b -> new Blast(b.readDouble(), b.readDouble(), b.readDouble()));
        public Type<Blast> type() { return TYPE; }
    }

    record Target(int x, int z) implements CustomPacketPayload {
        static final Type<Target> TYPE = make("target");
        static final StreamCodec<RegistryFriendlyByteBuf, Target> CODEC = StreamCodec.of(
                (b, p) -> { b.writeInt(p.x); b.writeInt(p.z); },
                b -> new Target(b.readInt(), b.readInt()));
        public Type<Target> type() { return TYPE; }
    }
}
