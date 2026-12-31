package com.projectzero.reach;

import com.projectzero.ProjectZero;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** What a people gives to someone it holds as its own, one of the two at a time: a blessing above, a pact below. */
public final class ReachPacts {
    private ReachPacts() {}

    /** The blessing: hearts and steadiness. The pact: harder hits, and the heat below does not count. */
    public static final double BLESSING_HEALTH = 6, BLESSING_STEADY = 0.25, PACT_DAMAGE = 0.08;
    private static final ResourceLocation ID = ProjectZero.id("reach_pact");

    public static @Nullable Realm of(Player p) {
        String s = ReachProgress.data(p).getString("pact");
        for (Realm r : Realm.values()) if (r.id.equals(s)) return r;
        return null;
    }

    public static void make(ServerPlayer p, Realm r) {
        ReachProgress.data(p).putString("pact", r.id);
        apply(p);
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable("notice.projectzero.reach.pact." + r.id));
    }

    /** Again after every death and login, because the modifiers are not saved. */
    static void apply(ServerPlayer p) {
        Realm r = of(p);
        set(p.getAttribute(Attributes.MAX_HEALTH), r == Realm.UPPER ? BLESSING_HEALTH : 0, AttributeModifier.Operation.ADD_VALUE);
        set(p.getAttribute(Attributes.KNOCKBACK_RESISTANCE), r == Realm.UPPER ? BLESSING_STEADY : 0, AttributeModifier.Operation.ADD_VALUE);
        set(p.getAttribute(Attributes.ATTACK_DAMAGE), r == Realm.UNDER ? PACT_DAMAGE : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static void set(@Nullable AttributeInstance a, double v, AttributeModifier.Operation op) {
        if (a == null) return;
        a.removeModifier(ID);
        if (v != 0) a.addTransientModifier(new AttributeModifier(ID, v, op));
    }
}
