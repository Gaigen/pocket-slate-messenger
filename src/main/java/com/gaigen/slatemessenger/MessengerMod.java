package com.gaigen.slatemessenger;

import com.gaigen.slatemessenger.MessengerProtocol.Request;
import com.gaigen.slatemessenger.platform.Environment;
import com.gaigen.slatemessenger.platform.ServerPlatform;
import net.minecraft.network.FriendlyByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class MessengerMod {
    private static final int MAX_REQUEST_BYTES = 1_240;
    private static final long MIN_REQUEST_INTERVAL_NANOS = 75_000_000L;
    private static final int REQUEST_BURST = 5;
    private final Map<ServerGamePacketListenerImpl, Long> requestBudget = new WeakHashMap<>();
    private final Map<ServerGamePacketListenerImpl, Long> downloadBudget = new WeakHashMap<>();
    private final Map<ServerGamePacketListenerImpl, Long> callBudget = new WeakHashMap<>();
    private final Map<ServerGamePacketListenerImpl, Long> noticeBudget = new WeakHashMap<>();
    private final MessengerCalls calls = new MessengerCalls();
    private NumberingConfig numbering = NumberingConfig.DEFAULT;

    public void onInitialize() {
        ServerPlatform.starting(server -> numbering = NumberingConfig.load(
                Environment.configDirectory().resolve("slate-messenger.json")));
        ServerPlatform.join((player, server) -> {
            if (!ServerPlatform.canSend(player, MessengerProtocol.STATE)
                    && !ServerPlatform.canSend(player, MessengerProtocol.STATE_V3)
                    && !ServerPlatform.canSend(player, MessengerProtocol.STATE_V4)
                    && !ServerPlatform.canSend(player, MessengerProtocol.STATE_V5)) return;
            var store = MessengerStore.get(server);
            store.configure(numbering);
            store.registerPlayer(player.getUUID(), player.getGameProfile().getName());
            publishNotices(store, player);
        });
        register(MessengerProtocol.REQUEST, MessengerProtocol.STATE, false, false, false);
        register(MessengerProtocol.REQUEST_V3, MessengerProtocol.STATE_V3, true, false, false);
        register(MessengerProtocol.REQUEST_V4, MessengerProtocol.STATE_V4, true, true, false);
        register(MessengerProtocol.REQUEST_V5, MessengerProtocol.STATE_V5, true, true, true);
        ServerPlatform.receive(NoticeProtocol.REQUEST, (server, player, handler, buffer) -> {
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
        ServerPlatform.endTick(server -> {
            if (server.getTickCount() % 20 == 0) calls.tick(server);
        });
        ServerPlatform.disconnect((player, server) ->
                calls.disconnect(server, player.getUUID()));
        ServerPlatform.stopping(calls::stop);
        ServerPlatform.receive(CallProtocol.REQUEST, (server, player, handler, buffer) -> {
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
                        && ServerPlatform.canSend(player, CallProtocol.UPDATE)) calls.handle(server, player, request);
            });
        });
        ServerPlatform.receive(VoiceProtocol.AUDIO, (server, player, handler, buffer) -> {
            if (buffer.readableBytes() == VoiceProtocol.PACKET_BYTES) {
                calls.relay(handler, VoiceProtocol.Frame.read(buffer));
            }
        });
        ServerPlatform.receive(MessengerProtocol.PHOTO_REQUEST,
                (server, player, handler, buffer) -> {
            if (buffer.readableBytes() != 16 || !permit(downloadBudget, handler)) return;
            UUID id = buffer.readUUID();
            server.execute(() -> {
                if (server.getPlayerList().getPlayer(player.getUUID()) != player
                        || !ServerPlatform.canSend(player, MessengerProtocol.PHOTO_REPLY)) return;
                byte[] photo = MessengerStore.get(server).photo(player.getUUID(), id);
                var response = new FriendlyByteBuf(Unpooled.buffer());
                response.writeUUID(id);
                response.writeByteArray(photo == null ? new byte[0] : photo);
                ServerPlatform.send(player, MessengerProtocol.PHOTO_REPLY, response);
            });
        });
    }

    static void publishNotices(MessengerStore store, ServerPlayer player) {
        if (player == null || !ServerPlatform.canSend(player, NoticeProtocol.UPDATE)) return;
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        store.notices(player.getUUID()).write(buffer);
        ServerPlatform.send(player, NoticeProtocol.UPDATE, buffer);
    }

    private void register(ResourceLocation channel, ResourceLocation reply, boolean media, boolean notices, boolean quotes) {
        int maxBytes = MAX_REQUEST_BYTES + (media ? MessengerPhoto.MAX_BYTES : 0) + (quotes ? 17 : 0);
        ServerPlatform.receive(channel, (server, player, handler, buffer) -> {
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
                        || !ServerPlatform.canSend(player, reply)) return;
                var store = MessengerStore.get(server);
                store.configure(numbering);
                var state = store.apply(player.getUUID(), player.getGameProfile().getName(), request,
                        System.currentTimeMillis(), System.nanoTime(), notices);
                var response = new FriendlyByteBuf(Unpooled.buffer());
                state.write(response, media, notices, quotes);
                ServerPlatform.send(player, reply, response);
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
