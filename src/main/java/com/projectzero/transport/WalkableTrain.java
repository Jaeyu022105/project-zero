package com.projectzero.transport;

import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/** A moving train whose passengers may leave their seats and walk about in it (DESIGN-DOCUMENT §16f). */
public interface WalkableTrain {
    @Nullable TrainConsist consist();

    TrainRiders riders();

    /** Sends the riders' places to the clients again after one of them changed. */
    void syncPlaces();

    /**
     * World position of the consist point (x, y, z) as riders are placed this tick, and the angle (radians, about
     * +y) that turns the consist's frame (forward = -x) onto the track there: {x, y, z, angle}. Null while unknown.
     */
    double @Nullable [] world(double x, double y, double z);

    /** Seed of the people aboard and the seats kept for ticket holders ({@link TrainCrew}). */
    long crew();

    Set<Integer> ticketSeats();

    /** A passenger pulled the bell cord: ring, and skip the rest of the ride for everyone aboard. */
    void pullCord(ServerPlayer by);

    /** False while the train sets passengers down itself (then nobody is kept aboard). */
    boolean holdsRiders();
}
