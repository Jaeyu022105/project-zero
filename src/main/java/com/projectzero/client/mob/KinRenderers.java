package com.projectzero.client.mob;

import com.projectzero.gates.hidden.HiddenDungeonRules;
import com.projectzero.mobs.goblin.AbstractGoblinEntity;
import com.projectzero.mobs.hobgoblin.AbstractHobgoblinEntity;
import com.projectzero.mobs.sentinel.SentinelRules;
import com.projectzero.registry.ModEntities;
import net.minecraftforge.client.event.EntityRenderersEvent;

/**
 * Wires every {@link KinLayers} build to its entity, its attack poses and its scale. Replaces the scaled
 * vanilla player models (and the borrowed drowned/stray/zombie skins) these mobs used as placeholders.
 */
public final class KinRenderers {
    private KinRenderers() {}

    /** Last Magistrate is drawn at 1.8 blocks and shown at its 3.6-block hitbox. */
    public static final float MAGISTRATE_SCALE = 2.0F;

    private static <T extends AbstractGoblinEntity> KinModel.Poser<T> goblin() {
        return (m, e, ls, la, age) -> GoblinPoses.apply(KinPoses.cast(m), e, age);
    }

    private static <T extends AbstractHobgoblinEntity> KinModel.Poser<T> hobgoblin() {
        return (m, e, ls, la, age) -> HobgoblinPoses.apply(KinPoses.cast(m), e, age);
    }

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.GOBLIN_CUTTER.get(),
                KinRenderer.<com.projectzero.mobs.goblin.GoblinCutterEntity>factory(KinLayers.GOBLIN_CUTTER, KinRenderers.goblin(), 0.35F, 1F, true));
        event.registerEntityRenderer(ModEntities.GOBLIN_SLINGER.get(),
                KinRenderer.<com.projectzero.mobs.goblin.GoblinSlingerEntity>factory(KinLayers.GOBLIN_SLINGER, KinRenderers.goblin(), 0.35F, 1F, false));
        event.registerEntityRenderer(ModEntities.GOBLIN_HEXER.get(),
                KinRenderer.<com.projectzero.mobs.goblin.GoblinHexerEntity>factory(KinLayers.GOBLIN_HEXER, KinRenderers.goblin(), 0.35F, 1F, false));
        event.registerEntityRenderer(ModEntities.GOBLIN_TOTEM_BEARER.get(),
                KinRenderer.<com.projectzero.mobs.goblin.GoblinTotemBearerEntity>factory(KinLayers.GOBLIN_TOTEM_BEARER, KinRenderers.goblin(), 0.4F, 1F, false));
        event.registerEntityRenderer(ModEntities.HOBGOBLIN_SHIELDBEARER.get(),
                KinRenderer.<com.projectzero.mobs.hobgoblin.HobgoblinShieldbearerEntity>factory(KinLayers.HOBGOBLIN_SHIELDBEARER, KinRenderers.hobgoblin(), 0.55F, 1F, false));
        event.registerEntityRenderer(ModEntities.HOBGOBLIN_SPEARMAN.get(),
                KinRenderer.<com.projectzero.mobs.hobgoblin.HobgoblinSpearmanEntity>factory(KinLayers.HOBGOBLIN_SPEARMAN, KinRenderers.hobgoblin(), 0.5F, 1F, false));
        event.registerEntityRenderer(ModEntities.HOBGOBLIN_CAPTAIN.get(),
                KinRenderer.<com.projectzero.mobs.hobgoblin.HobgoblinCaptainEntity>factory(KinLayers.HOBGOBLIN_CAPTAIN, KinRenderers.hobgoblin(), 0.55F, 1F, false));
        event.registerEntityRenderer(ModEntities.RIFTBOUND_SENTINEL.get(),
                KinRenderer.<com.projectzero.mobs.sentinel.RiftboundSentinelEntity>factory(KinLayers.RIFTBOUND_SENTINEL,
                        (m, e, ls, la, age) -> SentinelPoses.apply(m, e, age), 0.75F, SentinelRules.SCALE, false));
        event.registerEntityRenderer(ModEntities.RIFT_SCAVENGER.get(),
                KinRenderer.<com.projectzero.mobs.scavenger.RiftScavengerEntity>factory(KinLayers.RIFT_SCAVENGER,
                        (m, e, ls, la, age) -> ScavengerPoses.apply(m, e, age), 0.45F, 1F, false));
        event.registerEntityRenderer(ModEntities.MIST_WRAITH.get(),
                KinRenderer.<com.projectzero.sect.MistWraithEntity>factory(KinLayers.MIST_WRAITH,
                        (m, e, ls, la, age) -> MistWraithPoses.apply(m, e, age), 0.3F, 1F, false));
        event.registerEntityRenderer(ModEntities.STONE_STATUE.get(),
                KinRenderer.<com.projectzero.gates.hidden.StoneStatueEntity>factory(KinLayers.STONE_STATUE, null, 0.6F, 1F, false));
        event.registerEntityRenderer(ModEntities.HIDDEN_WARDEN.get(),
                KinRenderer.<com.projectzero.gates.hidden.HiddenWardenEntity>factory(KinLayers.HIDDEN_WARDEN, KinPoses::warden, 1.1F, HiddenDungeonRules.WARDEN_SCALE, false));
        event.registerEntityRenderer(ModEntities.HOLLOW_CHORISTER.get(),
                KinRenderer.<com.projectzero.gates.red.mob.HollowChoristerEntity>factory(KinLayers.HOLLOW_CHORISTER, KinPoses::chorister, 0.5F, 1F, false));
        event.registerEntityRenderer(ModEntities.BRINE_LANCER.get(),
                KinRenderer.<com.projectzero.gates.red.mob.BrineLancerEntity>factory(KinLayers.BRINE_LANCER, KinPoses::lancer, 0.5F, 1F, false));
        event.registerEntityRenderer(ModEntities.GULL_WRAITH.get(),
                KinRenderer.<com.projectzero.gates.red.mob.GullWraithEntity>factory(KinLayers.GULL_WRAITH, KinPoses::gull, 0.3F, 1F, false));
        event.registerEntityRenderer(ModEntities.LAST_MAGISTRATE.get(),
                KinRenderer.<com.projectzero.gates.red.mob.LastMagistrateEntity>factory(KinLayers.LAST_MAGISTRATE, KinPoses::magistrate, 0.6F, MAGISTRATE_SCALE, false));
    }
}
