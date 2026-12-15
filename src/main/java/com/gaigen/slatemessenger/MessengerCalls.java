package com.gaigen.slatemessenger;

import com.gaigen.slatemessenger.CallProtocol.Phase;
import com.gaigen.slatemessenger.CallProtocol.Request;
import com.gaigen.slatemessenger.CallProtocol.Update;
import com.retroconsolemedia.PhoneItem;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/** Call signaling runs on the server thread. The audio channel relays only accepted calls. */
final class MessengerCalls {
    private static final long RING_TIME = TimeUnit.SECONDS.toNanos(25);
    private static final long DIAL_DELAY = TimeUnit.SECONDS.toNanos(5);
    private static final long AUDIO_INTERVAL = TimeUnit.MILLISECONDS.toNanos(16);
    private static final long AUDIO_BURST = AUDIO_INTERVAL * 7;
    private final Map<UUID, Call> active = new HashMap<>();
    private final Map<UUID, Long> lastDial = new HashMap<>();

    private final Map<ServerGamePacketListenerImpl, AudioRoute> audio = new ConcurrentHashMap<>();

    void handle(MinecraftServer server, ServerPlayer player, Request request) {
        UUID owner = player.getUUID();
        var call = active.get(owner);
        switch (request.action()) {
            case STATUS -> status(player, call, Phase.IDLE, 0);
            case DIAL -> dial(server, player, request.target());
            case ANSWER -> {
                if (same(call, request.call()) && owner.equals(call.callee) && !call.connected) answer(server, call);
            }
            case END -> {
                if (same(call, request.call())) {
                    Phase end = call.connected ? Phase.ENDED
                            : owner.equals(call.caller) ? Phase.CANCELLED : Phase.DECLINED;
                    finish(server, call, end);
                }
            }
        }
    }

    private static boolean same(Call call, UUID id) {
        return call != null && call.id.equals(id);
    }

    private void dial(MinecraftServer server, ServerPlayer player, int target) {
        UUID owner = player.getUUID();
        var store = MessengerStore.get(server);
        int ownNumber = store.numberOf(owner);
        if (!PhoneNumber.valid(target) || !PhoneNumber.valid(ownNumber) || target == ownNumber) return;
        var current = active.get(owner);
        if (current != null) {
            status(player, current, Phase.IDLE, 0);
            return;
        }
        long now = System.nanoTime();
        Long previous = lastDial.putIfAbsent(owner, now);
        if (previous != null && now - previous < DIAL_DELAY) {
            status(player, null, Phase.BUSY, target);
            return;
        }
        lastDial.put(owner, now);
        UUID callee = store.ownerOf(target);
        var other = callee == null ? null : server.getPlayerList().getPlayer(callee);
        if (other == null || !hasPhone(other)) {
            if (callee != null) {
                UUID call = UUID.randomUUID();
                long time = System.currentTimeMillis();
                store.logCall(owner, call, target, Phase.OFFLINE, true, time);
                store.logCall(callee, call, ownNumber, Phase.MISSED, false, time);
                MessengerMod.publishNotices(store, player);
                MessengerMod.publishNotices(store, other);
            }
            status(player, null, Phase.OFFLINE, target);
        } else if (active.containsKey(callee)) {
            status(player, null, Phase.BUSY, target);
        } else if (!supportsAudio(player) || !supportsAudio(other)
                || !ServerPlayNetworking.canSend(other, CallProtocol.UPDATE)) {
            status(player, null, Phase.VOICE_REQUIRED, target);
        } else {
            var call = new Call(owner, callee, ownNumber, target, now);
            active.put(owner, call);
            active.put(callee, call);
            publish(server, call, Phase.RINGING);
        }
    }

    private void answer(MinecraftServer server, Call call) {
        if (System.nanoTime() - call.started >= RING_TIME) {
            finish(server, call, Phase.MISSED);
            return;
        }
        var caller = server.getPlayerList().getPlayer(call.caller);
        var callee = server.getPlayerList().getPlayer(call.callee);
        if (callee == null || !hasPhone(callee)) {
            finish(server, call, Phase.MISSED);
            return;
        }
        if (caller == null || !supportsAudio(caller) || !supportsAudio(callee)) {
            finish(server, call, Phase.VOICE_REQUIRED);
            return;
        }
        call.connected = true;
        call.callerConnection = caller.connection;
        call.calleeConnection = callee.connection;
        audio.put(call.callerConnection, new AudioRoute(call.id, call.calleeConnection));
        audio.put(call.calleeConnection, new AudioRoute(call.id, call.callerConnection));
        publish(server, call, Phase.CONNECTED);
    }

    private static boolean supportsAudio(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, VoiceProtocol.AUDIO);
    }

    private static boolean hasPhone(ServerPlayer player) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).getItem() instanceof PhoneItem) return true;
        }
        return false;
    }

    void relay(ServerGamePacketListenerImpl sender, VoiceProtocol.Frame frame) {
        var route = audio.get(sender);
        if (route == null || !route.call.equals(frame.call())) return;
        synchronized (route) {
            long now = System.nanoTime();
            if (audio.get(sender) != route || route.nextFrame - now > AUDIO_BURST) return;
            route.nextFrame = Math.max(now, route.nextFrame) + AUDIO_INTERVAL;
            var buffer = PacketByteBufs.create();
            frame.write(buffer);
            route.receiver.send(ServerPlayNetworking.createS2CPacket(VoiceProtocol.AUDIO, buffer));
        }
    }

    void tick(MinecraftServer server) {
        if (active.isEmpty()) return;
        long now = System.nanoTime();
        for (var player : new ArrayList<>(active.keySet())) {
            var call = active.get(player);
            if (call == null || !player.equals(call.caller)) continue;
            if (!call.connected && now - call.started >= RING_TIME) finish(server, call, Phase.MISSED);
        }
    }

    void disconnect(MinecraftServer server, UUID player) {
        var call = active.get(player);
        if (call != null) finish(server, call, call.connected ? Phase.ENDED
                : player.equals(call.callee) ? Phase.MISSED : Phase.CANCELLED);
        lastDial.remove(player);
    }

    void stop(MinecraftServer server) {
        for (var owner : new ArrayList<>(active.keySet())) disconnect(server, owner);
        lastDial.clear();
    }

    private void finish(MinecraftServer server, Call call, Phase result) {
        active.remove(call.caller);
        active.remove(call.callee);
        if (call.connected) {
            closeRoute(call.callerConnection);
            closeRoute(call.calleeConnection);
        }
        var store = MessengerStore.get(server);
        long time = System.currentTimeMillis();
        store.logCall(call.caller, call.id, call.calleeNumber, result, true, time);
        store.logCall(call.callee, call.id, call.callerNumber, result, false, time);
        publish(server, call, result);
        MessengerMod.publishNotices(store, server.getPlayerList().getPlayer(call.caller));
        MessengerMod.publishNotices(store, server.getPlayerList().getPlayer(call.callee));
    }

    private void closeRoute(ServerGamePacketListenerImpl sender) {
        var route = audio.get(sender);
        if (route != null) {
            synchronized (route) {
                audio.remove(sender, route);
            }
        }
    }

    private static void publish(MinecraftServer server, Call call, Phase phase) {
        var caller = server.getPlayerList().getPlayer(call.caller);
        var callee = server.getPlayerList().getPlayer(call.callee);
        if (caller != null) send(caller, call, phase, call.calleeNumber, true);
        if (callee != null) send(callee, call, phase, call.callerNumber, false);
    }

    private static void status(ServerPlayer player, Call call, Phase absent, int target) {
        if (call == null) send(player, null, absent, target, true);
        else {
            boolean outgoing = player.getUUID().equals(call.caller);
            send(player, call, call.connected ? Phase.CONNECTED : Phase.RINGING,
                    outgoing ? call.calleeNumber : call.callerNumber, outgoing);
        }
    }

    private static void send(ServerPlayer player, Call call, Phase phase, int target, boolean outgoing) {
        if (!ServerPlayNetworking.canSend(player, CallProtocol.UPDATE)) return;
        var store = MessengerStore.get(player.getServer());
        var update = new Update(supportsAudio(player), call == null ? null : call.id,
                phase, target, outgoing, System.currentTimeMillis(), store.prefix());
        var buffer = PacketByteBufs.create();
        update.write(buffer);
        ServerPlayNetworking.send(player, CallProtocol.UPDATE, buffer);
    }

    private static final class Call {
        private final UUID id = UUID.randomUUID();
        private final UUID caller;
        private final UUID callee;
        private final int callerNumber;
        private final int calleeNumber;
        private final long started;
        private boolean connected;
        private ServerGamePacketListenerImpl callerConnection;
        private ServerGamePacketListenerImpl calleeConnection;

        private Call(UUID caller, UUID callee, int callerNumber, int calleeNumber, long started) {
            this.caller = caller;
            this.callee = callee;
            this.callerNumber = callerNumber;
            this.calleeNumber = calleeNumber;
            this.started = started;
        }
    }

    private static final class AudioRoute {
        private final UUID call;
        private final ServerGamePacketListenerImpl receiver;
        private long nextFrame = System.nanoTime();

        private AudioRoute(UUID call, ServerGamePacketListenerImpl receiver) {
            this.call = call;
            this.receiver = receiver;
        }
    }
}
