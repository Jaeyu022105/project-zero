package com.projectzero.mobs;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.registry.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * Gives the Phase 2 roster its fixed rank wherever it appears outside a gate (DESIGN-DOCUMENT §22e: "a lord or
 * monster has a fixed rank", and the roster table's E/D/C per creature), the way goblins already rank themselves
 * on a natural spawn. Before this, wild spawns of these mobs had no rank or level, so they also had no System
 * nameplate (owner, 2026-12-21: "nameplates arent visible"). Gates, lairs and broods that scale a mob themselves
 * still win: they apply their own rank after this, and anything already scaled is left alone.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WildRanks {
    private WildRanks() {}

    private static Map<EntityType<?>, GateRank> ranks;

    private static Map<EntityType<?>, GateRank> ranks() {
        if (ranks == null) {
            Map<EntityType<?>, GateRank> m = new HashMap<>();
            // Roster round 1 (E-D).
            m.put(ModEntities.CRYSTAL_GNAWER.get(), GateRank.E);
            m.put(ModEntities.LANTERN_CRAWLER.get(), GateRank.E);
            m.put(ModEntities.SILKFANG_BROOD.get(), GateRank.D);
            m.put(ModEntities.LOOM_MATRON.get(), GateRank.D);
            m.put(ModEntities.TUSKED_RAMPAGER.get(), GateRank.D);
            m.put(ModEntities.GRAVEMOTH.get(), GateRank.D);
            // Roster round 2 (C).
            m.put(ModEntities.SCALEKIN_WARRIOR.get(), GateRank.C);
            m.put(ModEntities.SCALEKIN_SPITTER.get(), GateRank.C);
            m.put(ModEntities.SCALEKIN_BROOD_PRIEST.get(), GateRank.C);
            m.put(ModEntities.VOWLESS_SWORN.get(), GateRank.C);
            m.put(ModEntities.VOWLESS_LANCER.get(), GateRank.C);
            m.put(ModEntities.VOWLESS_BANNERET.get(), GateRank.C);
            m.put(ModEntities.RIME_HUSK.get(), GateRank.C);
            m.put(ModEntities.SALT_WALKER.get(), GateRank.C);
            m.put(ModEntities.SIREN.get(), GateRank.C);
            // The giants of the Nordic islands (§36s, §36t).
            m.put(com.projectzero.giants.GiantContent.FROST_GIANT.get(), com.projectzero.giants.GiantRules.RANK);
            m.put(com.projectzero.giants.GiantContent.FIRE_GIANT.get(), com.projectzero.giants.GiantRules.RANK);
            m.put(com.projectzero.giants.GiantContent.POLYPHEMUS.get(), com.projectzero.giants.GiantRules.CYCLOPS_RANK);
            ranks = m;
        }
        return ranks;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity mob)) return;
        if (MobScaling.isScaled(mob) || mob.hasCustomName()) return;
        GateRank rank = ranks().get(mob.getType());
        if (rank == null) return;
        MobScaling.apply(mob, rank, rank.randomLevel(mob.getRandom()));
    }
}
