package com.projectzero.client.anim;

import com.projectzero.client.ClientDodgeHandler;
import com.projectzero.client.ClientGuardHandler;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.WeaponFeelRules;
import net.minecraft.world.entity.player.Player;

/**
 * Whether a heavy two-handed blade (greatsword, great axe, hammer, scythe) is dragged behind a sprinting player
 * (DESIGN-DOCUMENT.md §26a). {@code AnimatedPlayerModel.applyHeavyCarry} blends in {@code StancePoses.HEAVY_DRAG}.
 * Resting on the shoulder is a stance: {@link StancePoses}.
 */
public enum HeavyCarry {
    NONE,
    /** Sprinting with a heavy two-handed blade dragging behind. */
    DRAGGING;

    public static HeavyCarry of(Player player) {
        if (player == null || player.isUsingItem() || player.isPassenger()) return NONE;
        WeaponClass wc = WeaponClassRules.forPlayer(player);
        if (!WeaponClassRules.isHeavyBlade(wc)) return NONE;
        if (ClientSkillVisuals.find(player.getId(), ClientSkillVisuals.Kind.ANIM) != null) return NONE;
        if (ClientGuardHandler.isGuarding() || ClientDodgeHandler.isRolling()) return NONE;
        return player.isSprinting() ? DRAGGING : NONE;
    }
}
