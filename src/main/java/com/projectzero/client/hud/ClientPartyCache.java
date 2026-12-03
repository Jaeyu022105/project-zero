package com.projectzero.client.hud;

import java.util.List;
import java.util.UUID;

/**
 * Party members shown under the player frame (top left). There is no party system yet: when one is built, its
 * sync packet calls {@link #set} and the HUD shows the members' bars. Empty means no party rows are drawn.
 */
public final class ClientPartyCache {
    private ClientPartyCache() {}

    /** One party member as last synced. Health and mana are current/max; level is shown as a small tag. */
    public record Member(UUID id, String name, int level, float health, float maxHealth, int mana, int maxMana) {}

    private static List<Member> members = List.of();

    public static List<Member> members() { return members; }
    public static void set(List<Member> list) { members = List.copyOf(list); }
    public static void clear() { members = List.of(); }
}
