package com.gaigen.slatemessenger.client;

import com.gaigen.slatemessenger.CallProtocol;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** Only an action taken on this client can enable its microphone for a call. */
final class CallConsent {
    private int dialedNumber;
    private long dialedAt;
    private UUID approvedCall;

    boolean dial(int number, long now) {
        if (dialedNumber != 0 && now - dialedAt < TimeUnit.SECONDS.toNanos(10)) return false;
        dialedNumber = number;
        dialedAt = now;
        return true;
    }

    void answer(UUID id) {
        approvedCall = id;
    }

    boolean update(CallProtocol.Update call, long now) {
        if (call.phase() == CallProtocol.Phase.RINGING) {
            if (call.outgoing() && call.peer() == dialedNumber && now - dialedAt < TimeUnit.SECONDS.toNanos(10)) {
                approvedCall = call.call();
            }
            dialedNumber = 0;
            return false;
        }
        if (call.phase() == CallProtocol.Phase.CONNECTED) {
            return approvedCall != null && approvedCall.equals(call.call());
        }
        if (call.phase() != CallProtocol.Phase.IDLE || approvedCall != null) clear();
        return false;
    }

    void clear() {
        dialedNumber = 0;
        approvedCall = null;
    }
}
