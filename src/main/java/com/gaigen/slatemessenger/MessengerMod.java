package com.gaigen.slatemessenger;

import com.gaigen.slatemessenger.MessengerProtocol.Request;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class MessengerMod implements ModInitializer {
    private static final int MAX_REQUEST_BYTES = 1_240;
    private static final long MIN_REQUEST_INTERVAL_NANOS = 75_000_000L;
    private static final int REQUEST_BURST = 5;
    private final Map<ServerGamePacketListenerImpl, Long> requestBudget = new WeakHashMap<>();
    private final Map<ServerGamePacketListenerImpl, Long> downloadBudget = new WeakHashMap<>();
    private final Map<ServerGamePacketListenerImpl, Long> callBudget = new WeakHashMap<>();
    private final Map<ServerGamePacketListenerImpl, Long> noticeBudget = new WeakHashMap<>();
    private final MessengerCalls calls = new MessengerCalls();
    private NumberingConfig numbering = NumberingConfig.DEFAULT;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> numbering = NumberingConfig.load(
                FabricLoader.getInstance().getConfigDir().resolve("slate-messenger.json")));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            var player = handler.getPlayer();
            if (!ServerPlayNetworking.canSend(player, MessengerProtocol.STATE)
                    && !ServerPlayNetworking.canSend(player, MessengerProtocol.STATE_V3)
                    && !ServerPlayNetworking.canSend(player, MessengerProtocol.STATE_V4)
                    && !ServerPlayNetworking.canSend(player, MessengerProtocol.STATE_V5)) return;
            var store = MessengerStore.get(server);
            store.configure(numbering);
            store.registerPlayer(player.getUUID(), player.getGameProfile().getName());
            publishNotices(store, player);
        });
        register(MessengerProtocol.REQUEST, MessengerProtocol.STATE, false, false, false);
        register(MessengerProtocol.REQUEST_V3, MessengerProtocol.STATE_V3, true, false, false);
        register(MessengerProtocol.REQUEST_V4, MessengerProtocol.STATE_V4, true, true, false);
        register(MessengerProtocol.REQUEST_V5, MessengerProtocol.STATE_V5, true, true, true);
        ServerPlayNetworking.registerGlobalReceiver(NoticeProtocol.REQUEST, (server, player, handler, buffer, sender) -> {
            if (buffer.readableBytes() > 16 || !permit(noticeBudget, handler)) return;
            final NoticeProtocol.Request request;
            try {
                request = NoticeProtocol.Request.read(buffer);
                if (buffer.isReadable()) return;
            } catch (RuntimeException malformedPacket) {
                return;
            }
            server.execute(() -> {
                if (server.getPlayerList().getPlayer(player.getUUID()) != player) return;
                var store = MessengerStore.get(server);
                store.markSeen(player.getUUID(), request);
                publishNotices(store, player);
            });
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 == 0) calls.tick(server);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                calls.disconnect(server, handler.getPlayer().getUUID()));
        ServerLifecycleEvents.SERVER_STOPPING.register(calls::stop);
        ServerPlayNetworking.registerGlobalReceiver(CallProtocol.REQUEST, (server, player, handler, buffer, sender) -> {
            if (buffer.readableBytes() > 25 || !permit(callBudget, handler)) return;
            CallProtocol.Request request;
            try {
                request = CallProtocol.Request.read(buffer);
                if (buffer.isReadable()) return;
            } catch (RuntimeException malformedPacket) {
                return;
            }
            server.execute(() -> {
                if (server.getPlayerList().getPlayer(player.getUUID()) == player
                        && ServerPlayNetworking.canSend(player, CallProtocol.UPDATE)) calls.handle(server, player, request);
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(VoiceProtocol.AUDIO, (server, player, handler, buffer, sender) -> {
            if (buffer.readableBytes() == VoiceProtocol.PACKET_BYTES) {
                calls.relay(handler, VoiceProtocol.Frame.read(buffer));
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(MessengerProtocol.PHOTO_REQUEST,
                (server, player, handler, buffer, sender) -> {
            if (buffer.readableBytes() != 16 || !permit(downloadBudget, handler)) return;
            UUID id = buffer.readUUID();
            server.execute(() -> {
                if (server.getPlayerList().getPlayer(player.getUUID()) != player
                        || !ServerPlayNetworking.canSend(player, MessengerProtocol.PHOTO_REPLY)) return;
                byte[] photo = MessengerStore.get(server).photo(player.getUUID(), id);
                var response = PacketByteBufs.create();
                response.writeUUID(id);
                response.writeByteArray(photo == null ? new byte[0] : photo);
                ServerPlayNetworking.send(player, MessengerProtocol.PHOTO_REPLY, response);
            });
        });
    }

    static void publishNotices(MessengerStore store, ServerPlayer player) {
        if (player == null || !ServerPlayNetworking.canSend(player, NoticeProtocol.UPDATE)) return;
        var buffer = PacketByteBufs.create();
        store.notices(player.getUUID()).write(buffer);
        ServerPlayNetworking.send(player, NoticeProtocol.UPDATE, buffer);
    }

    private void register(ResourceLocation channel, ResourceLocation reply, boolean media, boolean notices, boolean quotes) {
        int maxBytes = MAX_REQUEST_BYTES + (media ? MessengerPhoto.MAX_BYTES : 0) + (quotes ? 17 : 0);
        ServerPlayNetworking.registerGlobalReceiver(channel, (server, player, handler, buffer, sender) -> {
            if (buffer.readableBytes() > maxBytes || !permit(requestBudget, handler)) return;
            final Request request;
            try {
                request = Request.read(buffer, quotes);
                if (buffer.isReadable() || (!media && request.action() == MessengerProtocol.Action.SEND_PHOTO)) return;
            } catch (RuntimeException malformedPacket) {
                return;
            }

            server.execute(() -> {
                if (server.getPlayerList().getPlayer(player.getUUID()) != player
                        || !ServerPlayNetworking.canSend(player, reply)) return;
                var store = MessengerStore.get(server);
                store.configure(numbering);
                var state = store.apply(player.getUUID(), player.getGameProfile().getName(), request,
                        System.currentTimeMillis(), System.nanoTime(), notices);
                var response = PacketByteBufs.create();
                state.write(response, media, notices, quotes);
                ServerPlayNetworking.send(player, reply, response);
                if (state.result() == MessengerProtocol.Result.OK
                        && (request.action() == MessengerProtocol.Action.SEND
                        || request.action() == MessengerProtocol.Action.SEND_PHOTO)) {
                    var recipient = store.ownerOf(request.target());
                    if (recipient != null) publishNotices(store, server.getPlayerList().getPlayer(recipient));
                }
            });
        });
    }

    private synchronized boolean permit(Map<ServerGamePacketListenerImpl, Long> budget,
                                        ServerGamePacketListenerImpl handler) {
        long now = System.nanoTime();
        long credit = MIN_REQUEST_INTERVAL_NANOS * (REQUEST_BURST - 1);
        long next = Math.max(budget.getOrDefault(handler, now), now);
        if (next - now > credit) return false;
        budget.put(handler, next + MIN_REQUEST_INTERVAL_NANOS);
        return true;
    }
}
