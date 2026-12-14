package com.projectzero.client.anim;

import com.projectzero.client.ClientDodgeHandler;
import com.projectzero.client.ClientGuardHandler;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.WeaponFeelRules;
import net.minecraft.world.entity.player.Player;

/**
 * Client-side carry stance flag for heavy two-handed blades (greatsword, great axe, hammer, scythe)
 * so Claude's future idle/sprint poses can read shoulder-resting vs dragging states
 * (DESIGN-DOCUMENT.md §26a, Task 3).
 *
 * <p>TODO(claude-art): read {@link #of(Player)} inside {@code AnimatedPlayerModel} / {@code PlayerPoses}
 * to draw shoulder-resting and dragging heavy-weapon carry poses.
 */
public enum HeavyCarry {
    NONE,
    /** Idle or walking with a heavy two-handed blade resting on the shoulder. */
    RESTING,
    /** Sprinting with a heavy two-handed blade dragging behind. */
    DRAGGING;

    public static HeavyCarry of(Player player) {
        if (player == null || player.isUsingItem() || player.isPassenger()) return NONE;
        WeaponClass wc = WeaponClassRules.classify(player.getMainHandItem(), WeaponFeelRules.attackSpeed(player));
        if (!WeaponClassRules.isHeavyBlade(wc)) return NONE;
        if (ClientSkillVisuals.find(player.getId(), ClientSkillVisuals.Kind.ANIM) != null) return NONE;
        if (ClientGuardHandler.isGuarding() || ClientDodgeHandler.isRolling()) return NONE;
        return player.isSprinting() ? DRAGGING : RESTING;
    }
}
