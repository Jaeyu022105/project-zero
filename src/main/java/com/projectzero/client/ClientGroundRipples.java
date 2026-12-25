package com.projectzero.client;

import com.projectzero.network.GroundRipplePacket;

import java.util.ArrayDeque;
import java.util.Queue;

/** Blows waiting to be drawn, free of client classes so the packet loads on a server. */
public final class ClientGroundRipples {
    private ClientGroundRipples() {}

    private static final int MOST_WAITING = 16;
    private static final Queue<GroundRipplePacket> INCOMING = new ArrayDeque<>();

    public static void add(GroundRipplePacket packet) {
        if (INCOMING.size() < MOST_WAITING) INCOMING.add(packet);
    }

    public static GroundRipplePacket poll() {
        return INCOMING.poll();
    }
}
