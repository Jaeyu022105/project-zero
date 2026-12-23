package com.projectzero.client.anim;

import com.projectzero.client.ClientDodgeHandler;
import com.projectzero.client.ClientGuardHandler;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.WeaponFeelRules;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Client-side carry stance flag for heavy two-handed blades (greatsword, great axe, hammer, scythe)
 * so Claude's future idle/sprint poses can read shoulder-resting vs dragging states
 * (DESIGN-DOCUMENT.md §26a, Task 3).
 *
 * <p>{@code AnimatedPlayerModel.applyHeavyCarry} reads it to blend in {@code PlayerPoses.CARRY_REST} and
 * {@code CARRY_DRAG}.
 */
public enum HeavyCarry {
    NONE,
    /** Idle or walking with a heavy two-handed blade resting on the shoulder. */
    RESTING,
    /** Sprinting with a heavy two-handed blade dragging behind. */
    DRAGGING;

    public static HeavyCarry of(Player player) {
        if (player == null || player.isUsingItem() || player.isPassenger()) return NONE;
        WeaponClass wc = WeaponClassRules.forPlayer(player);
        if (!WeaponClassRules.isHeavyBlade(wc)) return NONE;
        if (ClientSkillVisuals.find(player.getId(), ClientSkillVisuals.Kind.ANIM) != null) return NONE;
        if (ClientGuardHandler.isGuarding() || ClientDodgeHandler.isRolling()) return NONE;
        if (player.isSprinting()) return DRAGGING;
        return player instanceof AbstractClientPlayer p && MoveState.of(p).inFight() ? NONE : RESTING;
    }
}
