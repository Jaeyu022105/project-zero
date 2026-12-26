package com.projectzero.combat.sound;

import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.hit.HitShape;
import com.projectzero.combat.moves.MoveDef;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.regex.Pattern;

/** What a blow was struck with, as far as the ear can tell. */
public enum Strike {
    SLASH, CHOP, PIERCE, BLUNT, FIST, LASH, CLAW;

    public final String id = name().toLowerCase(Locale.ROOT);

    /** A blow with a held weapon. {@code move} tells a sword's thrust from its cut; null counts as a cut. */
    public static Strike of(@Nullable WeaponClass wc, ItemStack weapon, @Nullable MoveDef move) {
        return of(wc, weapon, move != null && move.shape() != null && move.shape().kind() == HitShape.Kind.LINE);
    }

    public static Strike of(@Nullable WeaponClass wc, ItemStack weapon, boolean thrust) {
        if (wc == null) return BLUNT;
        return switch (wc) {
            case FIST -> FIST;
            case GAUNTLET, HAMMER, MACE, STAFF, WAND, IMPROVISED -> BLUNT;
            case WHIP -> LASH;
            case GREATSWORD, GREAT_AXE, AXE, SCYTHE -> CHOP;
            case TOOL -> weapon.getItem() instanceof ShovelItem ? BLUNT : weapon.getItem() instanceof PickaxeItem ? PIERCE : CHOP;
            case RAPIER -> PIERCE;
            case SPEAR, DAGGER, TWIN_DAGGERS, SHORT_SWORD, LONGSWORD, CURVED_BLADE, KATANA ->
                    isWooden(weapon) ? BLUNT : thrust ? PIERCE : SLASH;
        };
    }

    /** Practice swords and the like: they knock, they never ring. */
    public static boolean isWooden(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains("wooden");
    }

    // Monsters mostly carry their weapons in their model, not their hands, so the attack's own name says what lands.
    // The first line that matches wins.
    private static final Pattern HEAVY = Pattern.compile("tail|slam|stomp|bash|crush|smash|club|cudgel|hammer|maul|staff|kick|shoulder|shove|fist|punch|buffet|anvil|pillar|sceptre|censer");
    private static final Pattern TEETH = Pattern.compile("bite|fang|claw|rake|scratch|rend|jaw|snap|chomp|pincer|mandible|talon|swipe|pounce|devour|nip|flurry");
    private static final Pattern ROPE = Pattern.compile("whip|lash|vine|tendril|string|chain");
    private static final Pattern POINT = Pattern.compile("thrust|stab|lance|spear|jab|pierc|poke|gore|horn|tusk|beak|sting|rapier|needle");
    private static final Pattern HEAVY_EDGE = Pattern.compile("cleave|chop|halberd|hack");
    private static final Pattern EDGE = Pattern.compile("cut|slash|blade|sworn|oath|captain|knife");

    /** A monster's blow: by the attack's name, then by what it holds, then by what its body is made of. */
    public static Strike of(LivingEntity mob, @Nullable EnemyAttack attack) {
        if (attack != null) {
            String id = attack.id();
            if (HEAVY.matcher(id).find()) return BLUNT;
            if (TEETH.matcher(id).find()) return CLAW;
            if (ROPE.matcher(id).find()) return LASH;
            if (POINT.matcher(id).find()) return PIERCE;
            if (HEAVY_EDGE.matcher(id).find()) return CHOP;
            if (EDGE.matcher(id).find()) return SLASH;
        }
        ItemStack held = mob.getMainHandItem();
        if (!held.isEmpty()) {
            WeaponClass wc = WeaponClassRules.classifyByItemType(held);
            if (wc != null) return of(wc, held, false);
        }
        return switch (Surface.ofBody(mob)) {
            case HIDE, SCALE, CHITIN -> CLAW;
            case PLATE, STONE, WOOD, SLIME, CRYSTAL -> BLUNT;
            default -> FIST;
        };
    }
}
