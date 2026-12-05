package dev.scrollsmp.fx.mc;

import dev.scrollsmp.fx.proto.FxProtocol;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

final class FxPayloads {
    private FxPayloads() {
    }

    record Show(byte[] data) implements CustomPacketPayload {
        static final Type<Show> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(FxProtocol.NAMESPACE, FxProtocol.SHOW_PATH));
        static final StreamCodec<FriendlyByteBuf, Show> CODEC =
                StreamCodec.of((buf, payload) -> buf.writeBytes(payload.data()), buf -> new Show(rest(buf)));

        @Override
        public Type<Show> type() {
            return TYPE;
        }
    }

    record Hello(byte[] data) implements CustomPacketPayload {
        static final Type<Hello> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(FxProtocol.NAMESPACE, FxProtocol.HELLO_PATH));
        static final StreamCodec<FriendlyByteBuf, Hello> CODEC =
                StreamCodec.of((buf, payload) -> buf.writeBytes(payload.data()), buf -> new Hello(rest(buf)));

        @Override
        public Type<Hello> type() {
            return TYPE;
        }
    }

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(Show.TYPE, Show.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Hello.TYPE, Hello.CODEC);
    }

    private static byte[] rest(FriendlyByteBuf buf) {
        int length = buf.readableBytes();
        if (length > FxProtocol.MAX_MESSAGE_BYTES) {
            buf.skipBytes(length);
            return new byte[0];
        }
        byte[] data = new byte[length];
        buf.readBytes(data);
        return data;
    }
}
