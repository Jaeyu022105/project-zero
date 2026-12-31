package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.awakening.ShardCharge;
import com.projectzero.registry.ModBlockEntities;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import com.projectzero.fx.ModParticles;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only registration on the mod bus (renderers and container screens). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {}

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.JOB_CARD.get(), JobCardRenderer::new);
        event.registerEntityRenderer(ModEntities.TRAIN.get(), com.projectzero.client.TrainEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.AIRSHIP.get(), com.projectzero.client.AirshipRenderer::new);
        event.registerEntityRenderer(ModEntities.FERRY.get(), com.projectzero.client.AirshipRenderer::new);
        event.registerEntityRenderer(ModEntities.CABLE_CAR.get(), com.projectzero.client.AirshipRenderer::new);
        event.registerEntityRenderer(ModEntities.LINE_TRAIN.get(), com.projectzero.client.LineTrainRenderer::new);
        event.registerEntityRenderer(ModEntities.TRAIN_SEAT.get(), ctx ->
                new net.minecraft.client.renderer.entity.EntityRenderer<com.projectzero.transport.TrainSeatEntity>(ctx) {
                    @Override
                    public net.minecraft.resources.ResourceLocation getTextureLocation(com.projectzero.transport.TrainSeatEntity e) {
                        return null;
                    }
                    @Override
                    public boolean shouldRender(com.projectzero.transport.TrainSeatEntity e,
                                                net.minecraft.client.renderer.culling.Frustum frustum,
                                                double x, double y, double z) {
                        return false;
                    }
                });
        event.registerEntityRenderer(ModEntities.FURNITURE_SEAT.get(), ctx ->
                new net.minecraft.client.renderer.entity.EntityRenderer<com.projectzero.furniture.SeatEntity>(ctx) {
                    @Override
                    public net.minecraft.resources.ResourceLocation getTextureLocation(com.projectzero.furniture.SeatEntity e) {
                        return null;
                    }
                    @Override
                    public boolean shouldRender(com.projectzero.furniture.SeatEntity e,
                                                net.minecraft.client.renderer.culling.Frustum frustum,
                                                double x, double y, double z) {
                        return false;
                    }
                });
        event.registerEntityRenderer(ModEntities.ASSOCIATION_RECEPTIONIST.get(), AssociationStaffRenderer::new);
        event.registerEntityRenderer(ModEntities.ASSOCIATION_QUEST_CLERK.get(), AssociationStaffRenderer::new);
        event.registerEntityRenderer(ModEntities.ASSOCIATION_APPRAISER.get(), AssociationStaffRenderer::new);
        event.registerEntityRenderer(ModEntities.ASSOCIATION_LOUNGE_HUNTER.get(), AssociationStaffRenderer::new);
        event.registerEntityRenderer(ModEntities.TOWNSFOLK.get(), TownsfolkRenderer::new);
        event.registerEntityRenderer(ModEntities.TRAIN_PERSON.get(), TownsfolkRenderer::new);
        event.registerEntityRenderer(ModEntities.MENTOR.get(), MentorRenderer::new);
        event.registerEntityRenderer(ModEntities.STORY_HUNTER.get(), StoryHunterRenderer::new);
        event.registerEntityRenderer(ModEntities.NPC_GUILD_MEMBER.get(), NpcGuildMemberRenderer::new);
        event.registerEntityRenderer(ModEntities.ASHEN_ROGUE.get(), AshenRogueRenderer::new);
        com.projectzero.client.mob.KinRenderers.register(event);
        event.registerEntityRenderer(ModEntities.SLING_STONE.get(), com.projectzero.client.mob.SlingStoneRenderer::new);
        event.registerEntityRenderer(ModEntities.SPELL_PROJECTILE.get(), com.projectzero.client.magic.SpellProjectileRenderer::new);
        event.registerEntityRenderer(ModEntities.GOBLIN_WAR_TOTEM.get(), com.projectzero.client.mob.GoblinWarTotemRenderer::new);
        event.registerEntityRenderer(ModEntities.SECT_MEMBER.get(), com.projectzero.client.mob.SectMemberRenderer::new);
        event.registerEntityRenderer(ModEntities.SPIRE_MAGE.get(), com.projectzero.client.mob.SpireMageRenderer::new);
        event.registerEntityRenderer(ModEntities.MIST_MACAQUE.get(), com.projectzero.client.mob.MistMacaqueRenderer::new);
        event.registerEntityRenderer(ModEntities.HOUZHAN.get(), com.projectzero.client.mob.HouzhanRenderer::new);
        event.registerEntityRenderer(ModEntities.MIST_DOUBLE.get(), com.projectzero.client.mob.MistDoubleRenderer::new);
        event.registerEntityRenderer(ModEntities.MANA_SLIME.get(), com.projectzero.client.mob.CoreSlimeRenderer::new);
        event.registerEntityRenderer(ModEntities.BRINE_SLIME.get(), com.projectzero.client.mob.CoreSlimeRenderer::new);
        event.registerEntityRenderer(ModEntities.SULFUR_SLIME.get(), com.projectzero.client.mob.CoreSlimeRenderer::new);
        event.registerEntityRenderer(ModEntities.BOG_SLIME.get(), com.projectzero.client.mob.CoreSlimeRenderer::new);
        event.registerEntityRenderer(ModEntities.RIME_SLIME.get(), com.projectzero.client.mob.CoreSlimeRenderer::new);
        event.registerEntityRenderer(ModEntities.SNAPJAW.get(), com.projectzero.client.mob.PlantRenderer.<com.projectzero.mobs.plant.SnapjawEntity, com.projectzero.client.mob.SnapjawModel>factory(
                ctx -> new com.projectzero.client.mob.SnapjawModel(ctx.bakeLayer(com.projectzero.client.mob.SnapjawModel.LAYER)), "snapjaw", false, 0.5F));
        event.registerEntityRenderer(ModEntities.SPITBLOOM.get(), com.projectzero.client.mob.PlantRenderer.<com.projectzero.mobs.plant.SpitbloomEntity, com.projectzero.client.mob.SpitbloomModel>factory(
                ctx -> new com.projectzero.client.mob.SpitbloomModel(ctx.bakeLayer(com.projectzero.client.mob.SpitbloomModel.LAYER)), "spitbloom", false, 0.45F));
        event.registerEntityRenderer(ModEntities.THORNWALKER.get(), com.projectzero.client.mob.PlantRenderer.<com.projectzero.mobs.plant.ThornwalkerEntity, com.projectzero.client.mob.ThornwalkerModel>factory(
                ctx -> new com.projectzero.client.mob.ThornwalkerModel(ctx.bakeLayer(com.projectzero.client.mob.ThornwalkerModel.LAYER)), "thornwalker", true, 0.55F));
        event.registerEntityRenderer(ModEntities.RIFT_VINE.get(), com.projectzero.client.mob.PlantRenderer.<com.projectzero.mobs.plant.RiftVineEntity, com.projectzero.client.mob.RiftVineModel>factory(
                ctx -> new com.projectzero.client.mob.RiftVineModel(ctx.bakeLayer(com.projectzero.client.mob.RiftVineModel.LAYER)), "rift_vine", true, 0.5F));
        event.registerEntityRenderer(ModEntities.SPORE_MOTHER.get(), com.projectzero.client.mob.SporeMotherRenderer::new);
        event.registerEntityRenderer(ModEntities.POISON_SEED.get(), com.projectzero.client.mob.PoisonSeedRenderer::new);
        event.registerEntityRenderer(ModEntities.ORC_BRUTE.get(),
                com.projectzero.client.mob.OrcRenderer.factory(com.projectzero.client.mob.OrcModel.BRUTE, "orc_brute", 0.8F,
                        com.projectzero.mobs.orc.OrcRules.BRUTE_SCALE));
        event.registerEntityRenderer(ModEntities.ORC_RAVAGER.get(),
                com.projectzero.client.mob.OrcRenderer.factory(com.projectzero.client.mob.OrcModel.RAVAGER, "orc_ravager", 0.7F,
                        com.projectzero.mobs.orc.OrcRules.RAVAGER_SCALE));
        event.registerEntityRenderer(ModEntities.ORC_BONECALLER.get(),
                com.projectzero.client.mob.OrcRenderer.factory(com.projectzero.client.mob.OrcModel.BONECALLER, "orc_bonecaller", 0.65F,
                        com.projectzero.mobs.orc.OrcRules.BONECALLER_SCALE));
        event.registerEntityRenderer(ModEntities.WARG.get(), com.projectzero.client.mob.WargRenderer::new);
        event.registerEntityRenderer(ModEntities.CRYSTAL_GNAWER.get(), com.projectzero.client.mob.BeastRenderer.<com.projectzero.mobs.beast.CrystalGnawerEntity, com.projectzero.client.mob.CrystalGnawerModel>factory(
                ctx -> new com.projectzero.client.mob.CrystalGnawerModel(ctx.bakeLayer(com.projectzero.client.mob.CrystalGnawerModel.LAYER)), "crystal_gnawer", 0.4F, 1.0F));
        event.registerEntityRenderer(ModEntities.LANTERN_CRAWLER.get(), com.projectzero.client.mob.BeastRenderer.<com.projectzero.mobs.beast.LanternCrawlerEntity, com.projectzero.client.mob.LanternCrawlerModel>factory(
                ctx -> new com.projectzero.client.mob.LanternCrawlerModel(ctx.bakeLayer(com.projectzero.client.mob.LanternCrawlerModel.LAYER)), "lantern_crawler", 0.5F, 1.0F));
        event.registerEntityRenderer(ModEntities.SILKFANG_BROOD.get(), com.projectzero.client.mob.BeastRenderer.<com.projectzero.mobs.beast.SilkfangBroodEntity, com.projectzero.client.mob.SilkfangBroodModel>factory(
                ctx -> new com.projectzero.client.mob.SilkfangBroodModel(ctx.bakeLayer(com.projectzero.client.mob.SilkfangBroodModel.LAYER)), "silkfang_brood", 0.3F, 1.0F));
        event.registerEntityRenderer(ModEntities.LOOM_MATRON.get(), com.projectzero.client.mob.BeastRenderer.<com.projectzero.mobs.beast.LoomMatronEntity, com.projectzero.client.mob.LoomMatronModel>factory(
                ctx -> new com.projectzero.client.mob.LoomMatronModel(ctx.bakeLayer(com.projectzero.client.mob.LoomMatronModel.LAYER)), "loom_matron", 1.0F, 1.0F));
        event.registerEntityRenderer(ModEntities.TUSKED_RAMPAGER.get(), com.projectzero.client.mob.BeastRenderer.<com.projectzero.mobs.beast.TuskedRampagerEntity, com.projectzero.client.mob.TuskedRampagerModel>factory(
                ctx -> new com.projectzero.client.mob.TuskedRampagerModel(ctx.bakeLayer(com.projectzero.client.mob.TuskedRampagerModel.LAYER)), "tusked_rampager", 1.0F, 1.0F));
        event.registerEntityRenderer(ModEntities.GRAVEMOTH.get(), com.projectzero.client.mob.BeastRenderer.<com.projectzero.mobs.beast.GravemothEntity, com.projectzero.client.mob.GravemothModel>factory(
                ctx -> new com.projectzero.client.mob.GravemothModel(ctx.bakeLayer(com.projectzero.client.mob.GravemothModel.LAYER)), "gravemoth", 0.3F, 1.0F));
        event.registerEntityRenderer(ModEntities.WEB_SNARE.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(com.projectzero.den.DenEntities.GLOB.get(), com.projectzero.client.magic.glyph.DenGlobRenderer::new);
        event.registerEntityRenderer(com.projectzero.den.DenEntities.FALLEN_BOSS.get(), com.projectzero.client.wave.FallenBossRenderer::new);
        event.registerEntityRenderer(com.projectzero.den.DenEntities.GHOST_TRAIN.get(), GhostTrainRenderer::new);
        event.registerEntityRenderer(com.projectzero.den.DenEntities.GLYPH_SHARD.get(), com.projectzero.client.magic.glyph.GlyphShardRenderer::new);
        event.registerEntityRenderer(ModEntities.SCALEKIN_WARRIOR.get(), com.projectzero.client.mob.BeastRenderer.<com.projectzero.mobs.scalekin.ScalekinWarriorEntity, com.projectzero.client.mob.ScalekinWarriorModel>factory(
                ctx -> new com.projectzero.client.mob.ScalekinWarriorModel(ctx.bakeLayer(com.projectzero.client.mob.ScalekinWarriorModel.LAYER)), "scalekin_warrior", 0.6F, 1.0F));
        event.registerEntityRenderer(ModEntities.SCALEKIN_SPITTER.get(), com.projectzero.client.mob.BeastRenderer.<com.projectzero.mobs.scalekin.ScalekinSpitterEntity, com.projectzero.client.mob.ScalekinSpitterModel>factory(
                ctx -> new com.projectzero.client.mob.ScalekinSpitterModel(ctx.bakeLayer(com.projectzero.client.mob.ScalekinSpitterModel.LAYER)), "scalekin_spitter", 0.5F, 1.0F));
        event.registerEntityRenderer(ModEntities.SCALEKIN_BROOD_PRIEST.get(), com.projectzero.client.mob.BeastRenderer.<com.projectzero.mobs.scalekin.ScalekinBroodPriestEntity, com.projectzero.client.mob.ScalekinBroodPriestModel>factory(
                ctx -> new com.projectzero.client.mob.ScalekinBroodPriestModel(ctx.bakeLayer(com.projectzero.client.mob.ScalekinBroodPriestModel.LAYER)), "scalekin_brood_priest", 0.5F, 1.0F));
        event.registerEntityRenderer(ModEntities.VOWLESS_SWORN.get(), com.projectzero.client.mob.BeastRenderer.<com.projectzero.mobs.vowless.VowlessSwornEntity, com.projectzero.client.mob.VowlessSwornModel>factory(
                ctx -> new com.projectzero.client.mob.VowlessSwornModel(ctx.bakeLayer(com.projectzero.client.mob.VowlessSwornModel.LAYER)), "vowless_sworn", 0.6F, 1.0F));
        event.registerEntityRenderer(ModEntities.VOWLESS_LANCER.get(), com.projectzero.client.mob.BeastRenderer.<com.projectzero.mobs.vowless.VowlessLancerEntity, com.projectzero.client.mob.VowlessLancerModel>factory(
                ctx -> new com.projectzero.client.mob.VowlessLancerModel(ctx.bakeLayer(com.projectzero.client.mob.VowlessLancerModel.LAYER)), "vowless_lancer", 0.6F, 1.0F));
        event.registerEntityRenderer(ModEntities.VOWLESS_BANNERET.get(), com.projectzero.client.mob.BeastRenderer.<com.projectzero.mobs.vowless.VowlessBanneretEntity, com.projectzero.client.mob.VowlessBanneretModel>factory(
                ctx -> new com.projectzero.client.mob.VowlessBanneretModel(ctx.bakeLayer(com.projectzero.client.mob.VowlessBanneretModel.LAYER)), "vowless_banneret", 0.6F, 1.0F));
        event.registerEntityRenderer(ModEntities.RIME_HUSK.get(), com.projectzero.client.mob.BeastRenderer.<com.projectzero.mobs.undead.RimeHuskEntity, com.projectzero.client.mob.RimeHuskModel>factory(
                ctx -> new com.projectzero.client.mob.RimeHuskModel(ctx.bakeLayer(com.projectzero.client.mob.RimeHuskModel.LAYER)), "rime_husk", 0.5F, 1.0F));
        event.registerEntityRenderer(ModEntities.SALT_WALKER.get(), com.projectzero.client.mob.BeastRenderer.<com.projectzero.mobs.undead.SaltWalkerEntity, com.projectzero.client.mob.SaltWalkerModel>factory(
                ctx -> new com.projectzero.client.mob.SaltWalkerModel(ctx.bakeLayer(com.projectzero.client.mob.SaltWalkerModel.LAYER)), "salt_walker", 0.5F, 1.0F));
        event.registerEntityRenderer(ModEntities.BRINE_SPIT.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.WARG_RIDER.get(),
                com.projectzero.client.mob.OrcRenderer.factory(com.projectzero.client.mob.OrcModel.RIDER, "warg_rider", 0.65F,
                        com.projectzero.mobs.orc.OrcRules.RIDER_SCALE));
        event.registerEntityRenderer(ModEntities.ORC_WARBOSS.get(),
                com.projectzero.client.mob.OrcRenderer.factory(com.projectzero.client.mob.OrcModel.WARBOSS, "orc_warboss", 1.1F,
                        com.projectzero.mobs.orc.OrcRules.WARBOSS_SCALE));
        event.registerEntityRenderer(ModEntities.ROOTWALKER.get(), com.projectzero.client.mob.RootwalkerRenderer::new);
        event.registerEntityRenderer(ModEntities.OLD_MOSSBACK.get(), com.projectzero.client.mob.OldMossbackRenderer::new);
        event.registerEntityRenderer(ModEntities.ROOT_BOULDER.get(), com.projectzero.client.mob.RootBoulderRenderer::new);
        event.registerEntityRenderer(ModEntities.DUSK_BLADE.get(),
                com.projectzero.client.mob.DuskElfRenderer.factory(com.projectzero.client.mob.DuskElfModel.BLADE, "dusk_blade", 0.5F));
        event.registerEntityRenderer(ModEntities.DUSKBORN_SPELLBLADE.get(),
                com.projectzero.client.mob.DuskElfRenderer.factory(com.projectzero.client.mob.DuskElfModel.SPELLBLADE, "duskborn_spellblade", 0.5F));
        event.registerEntityRenderer(ModEntities.RIFT_MAGUS.get(), com.projectzero.client.mob.RiftMagusRenderer::new);
        event.registerEntityRenderer(ModEntities.DUSK_ARCHER.get(),
                com.projectzero.client.mob.DuskElfRenderer.factory(com.projectzero.client.mob.DuskElfModel.ARCHER, "dusk_archer", 0.5F));
        event.registerEntityRenderer(ModEntities.HEXWEAVER.get(),
                com.projectzero.client.mob.DuskElfRenderer.factory(com.projectzero.client.mob.DuskElfModel.HEXWEAVER, "hexweaver", 0.5F));
        event.registerEntityRenderer(ModEntities.DUSK_WARDEN.get(),
                com.projectzero.client.mob.DuskElfRenderer.factory(com.projectzero.client.mob.DuskElfModel.WARDEN, "dusk_warden", 0.7F,
                        com.projectzero.mobs.duskborn.DuskbornRules.WARDEN_SCALE));
        event.registerEntityRenderer(ModEntities.DUSK_BOLT.get(), com.projectzero.client.mob.FlameBoltRenderer.duskBolt());
        event.registerEntityRenderer(ModEntities.YOUNG_WYVERN.get(), com.projectzero.client.mob.YoungWyvernRenderer::new);
        event.registerEntityRenderer(ModEntities.GLOOMHOLLOW_WYVERN.get(), ctx -> new com.projectzero.client.mob.WyrmRenderer(ctx, com.projectzero.client.mob.WyrmRigs.GLOOMHOLLOW_WYVERN));
        event.registerEntityRenderer(ModEntities.REEDMIRE_WYVERN.get(), ctx -> new com.projectzero.client.mob.WyrmRenderer(ctx, com.projectzero.client.mob.WyrmRigs.REEDMIRE_WYVERN));
        event.registerEntityRenderer(ModEntities.RIMECREST_WYVERN.get(), ctx -> new com.projectzero.client.mob.WyrmRenderer(ctx, com.projectzero.client.mob.WyrmRigs.RIMECREST_WYVERN));
        // Hailwing: its own four-wing rig (tools/mobs/wyrms.py, DESIGN §32d)
        event.registerEntityRenderer(ModEntities.HAILWING_DRAKE.get(), ctx -> new com.projectzero.client.mob.WyrmRenderer(ctx, com.projectzero.client.mob.WyrmRigs.HAILWING_DRAKE));
        event.registerEntityRenderer(ModEntities.ASHKARRON.get(), ctx -> new com.projectzero.client.mob.WyrmRenderer(ctx, com.projectzero.client.mob.ElderRigs.ASHKARRON));
        event.registerEntityRenderer(ModEntities.MERROWGAST.get(), ctx -> new com.projectzero.client.mob.WyrmRenderer(ctx, com.projectzero.client.mob.ElderRigs.MERROWGAST));
        event.registerEntityRenderer(ModEntities.CAELTHRAX.get(), ctx -> new com.projectzero.client.mob.WyrmRenderer(ctx, com.projectzero.client.mob.ElderRigs.CAELTHRAX));
        event.registerEntityRenderer(ModEntities.ISVARTH.get(), ctx -> new com.projectzero.client.mob.WyrmRenderer(ctx, com.projectzero.client.mob.ElderRigs.ISVARTH));
        event.registerEntityRenderer(ModEntities.CRAGBACK_DRAKE.get(), ctx -> new com.projectzero.client.mob.WyrmRenderer(ctx, com.projectzero.client.mob.WyrmRigs.CRAGBACK_DRAKE));
        event.registerEntityRenderer(ModEntities.CINDERHORN_DRAKE.get(), ctx -> new com.projectzero.client.mob.WyrmRenderer(ctx, com.projectzero.client.mob.WyrmRigs.CINDERHORN_DRAKE));
        event.registerEntityRenderer(ModEntities.STORMTHREAD_SERPENT.get(), com.projectzero.client.mob.StormthreadSerpentRenderer::new);
        event.registerEntityRenderer(ModEntities.WYVERN_BOLT.get(), com.projectzero.client.mob.FlameBoltRenderer.wyvernFire());
        event.registerEntityRenderer(ModEntities.MONOLITH_GIANT.get(), com.projectzero.client.mob.MonolithGiantRenderer::new);
        event.registerEntityRenderer(ModEntities.RUINHORN.get(), com.projectzero.client.mob.RuinhornRenderer::new);
        event.registerEntityRenderer(ModEntities.TRIMAW.get(), com.projectzero.client.mob.TrimawRenderer::new);
        event.registerEntityRenderer(ModEntities.VARGHAST.get(), com.projectzero.client.mob.VarghastRenderer::new);
        event.registerEntityRenderer(ModEntities.NITHRAK.get(), com.projectzero.client.mob.NithrakRenderer::new);
        event.registerEntityRenderer(ModEntities.GLASSWING.get(), com.projectzero.client.mob.GlasswingRenderer::new);
        event.registerEntityRenderer(ModEntities.RAINMANE.get(), com.projectzero.client.mob.RainmaneRenderer::new);
        event.registerEntityRenderer(ModEntities.JORMUNGAND.get(), com.projectzero.client.mob.JormungandRenderer::new);
        event.registerEntityRenderer(ModEntities.CHARYBDIS.get(), com.projectzero.client.mob.CharybdisRenderer::new);
        event.registerEntityRenderer(ModEntities.MAELSTROM_STONE.get(), com.projectzero.client.mob.MaelstromStoneRenderer::new);
        event.registerEntityRenderer(ModEntities.TRAINING_DUMMY.get(), com.projectzero.client.mob.TrainingDummyRenderer::new);
        event.registerEntityRenderer(ModEntities.YARD_MASTER.get(), com.projectzero.client.YardMasterRenderer::new);
        event.registerEntityRenderer(ModEntities.SKYRIDGE_COLOSSUS.get(), com.projectzero.client.mob.SkyridgeColossusRenderer::new);
        event.registerEntityRenderer(ModEntities.BRIARHOLD.get(), com.projectzero.client.mob.BriarholdRenderer::new);
        event.registerEntityRenderer(ModEntities.PROVING_SHADE.get(), com.projectzero.client.mob.ProvingShadeRenderer::new);
        event.registerEntityRenderer(ModEntities.BICYCLE.get(), com.projectzero.client.city.BicycleRenderer::new);
        event.registerEntityRenderer(ModEntities.FAERING.get(), com.projectzero.client.sea.ship.ShipRenderer::new);
        event.registerEntityRenderer(ModEntities.LONGSHIP.get(), com.projectzero.client.sea.ship.ShipRenderer::new);
        event.registerEntityRenderer(net.minecraft.world.entity.EntityType.BOAT, c -> new com.projectzero.client.sea.swell.SwellBoatRenderer(c, false));
        event.registerEntityRenderer(net.minecraft.world.entity.EntityType.CHEST_BOAT, c -> new com.projectzero.client.sea.swell.SwellBoatRenderer(c, true));
        // Sea wave and Mire Hydra renderers: client/wave/WaveClient (small sea life) and client/sea/SeaGiantClient.
        event.registerBlockEntityRenderer(ModBlockEntities.GATE_PORTAL.get(), GateRiftRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.BOUNTY_BOARD.get(), BountyBoardRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterDimensionSpecialEffects(
            net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent event) {
        event.register(ProjectZero.id("red_gate"), new RedGateSkyEffects());
        event.register(ProjectZero.id("reckoning"), new ReckoningSkyEffects());
        // Layered clouds and sky for the overworld; dimensions that borrow its effects keep vanilla clouds.
        event.register(net.minecraft.world.level.dimension.BuiltinDimensionTypes.OVERWORLD_EFFECTS,
                new com.projectzero.client.sky.OverworldSkyEffects());
    }

    /** Ancient gate runes take the gate's rank color while it is open, and a dead grey once cleared. */
    @SubscribeEvent
    public static void onRegisterBlockColors(net.minecraftforge.client.event.RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> {
            if (tint != 0) return -1;
            if (!state.getValue(com.projectzero.gates.AncientGateStoneBlock.LIT)) return 0xFF34343C;
            return state.getValue(com.projectzero.gates.AncientGateStoneBlock.RANK).argb();
        }, com.projectzero.registry.ModBlocks.ANCIENT_GATE_STONE.get());
    }

    @SubscribeEvent
    public static void onRegisterParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.GLOW.get(), ManaParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SPARK.get(), ManaParticle.Provider::new);
        event.registerSpriteSet(ModParticles.RUNE.get(), ManaParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SHARD.get(), ManaParticle.Provider::new);
        event.registerSpriteSet(ModParticles.MOTE.get(), ManaParticle.Provider::new);
        event.registerSpriteSet(ModParticles.STREAK.get(), ManaParticle.Provider::new);
        event.registerSpriteSet(ModParticles.INFLOW.get(), ManaParticle.Provider::new);
        event.registerSpriteSet(ModParticles.DROP.get(), ManaParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LEAF.get(), ManaParticle.Provider::new);
        event.registerSpriteSet(ModParticles.FIREFLY.get(), ManaParticle.Provider::new);
    }

    @SubscribeEvent
    public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GauntletLayer.WIDE, () -> GauntletLayer.create(false));
        event.registerLayerDefinition(GauntletLayer.SLIM, () -> GauntletLayer.create(true));
        event.registerLayerDefinition(BackpackLayer.WIDE, () -> BackpackLayer.create(false));
        event.registerLayerDefinition(BackpackLayer.SLIM, () -> BackpackLayer.create(true));
        event.registerLayerDefinition(com.projectzero.client.anim.Joints.PLAYER, () -> com.projectzero.client.anim.Joints.player(false));
        event.registerLayerDefinition(com.projectzero.client.anim.Joints.PLAYER_SLIM, () -> com.projectzero.client.anim.Joints.player(true));
        event.registerLayerDefinition(com.projectzero.client.anim.Joints.ARMOR_INNER,
                () -> com.projectzero.client.anim.Joints.armor(com.projectzero.client.anim.Joints.INNER, true));
        event.registerLayerDefinition(com.projectzero.client.anim.Joints.ARMOR_OUTER,
                () -> com.projectzero.client.anim.Joints.armor(com.projectzero.client.anim.Joints.OUTER, false));
        com.projectzero.client.mob.KinLayers.register(event);
        event.registerLayerDefinition(com.projectzero.client.mob.HouzhanModel.LAYER,
                com.projectzero.client.mob.HouzhanModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.MistMacaqueModel.LAYER,
                com.projectzero.client.mob.MistMacaqueModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.SporeMotherModel.LAYER,
                com.projectzero.client.mob.SporeMotherModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.OrcModel.BRUTE,
                com.projectzero.client.mob.OrcModel::createBruteLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.OrcModel.RAVAGER,
                com.projectzero.client.mob.OrcModel::createRavagerLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.OrcModel.BONECALLER,
                com.projectzero.client.mob.OrcModel::createBonecallerLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.OrcModel.RIDER,
                com.projectzero.client.mob.OrcModel::createRiderLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.OrcModel.WARBOSS,
                com.projectzero.client.mob.OrcModel::createWarbossLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.RootwalkerModel.LAYER,
                com.projectzero.client.mob.RootwalkerModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.OldMossbackModel.LAYER,
                com.projectzero.client.mob.OldMossbackModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.RootBoulderModel.LAYER,
                com.projectzero.client.mob.RootBoulderModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.CoreSlimeModel.MANA,
                com.projectzero.client.mob.CoreSlimeModel::createManaLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.CoreSlimeModel.BRINE,
                com.projectzero.client.mob.CoreSlimeModel::createBrineLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.CoreSlimeModel.SULFUR,
                com.projectzero.client.mob.CoreSlimeModel::createSulfurLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.CoreSlimeModel.BOG,
                com.projectzero.client.mob.CoreSlimeModel::createBogLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.CoreSlimeModel.RIME,
                com.projectzero.client.mob.CoreSlimeModel::createRimeLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.SnapjawModel.LAYER,
                com.projectzero.client.mob.SnapjawModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.SpitbloomModel.LAYER,
                com.projectzero.client.mob.SpitbloomModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.ThornwalkerModel.LAYER,
                com.projectzero.client.mob.ThornwalkerModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.RiftVineModel.LAYER,
                com.projectzero.client.mob.RiftVineModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.PoisonSeedModel.LAYER,
                com.projectzero.client.mob.PoisonSeedModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.DuskElfModel.BLADE,
                com.projectzero.client.mob.DuskElfModel::createBladeLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.DuskElfModel.ARCHER,
                com.projectzero.client.mob.DuskElfModel::createArcherLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.RuinhornModel.LAYER,
                com.projectzero.client.mob.RuinhornModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.TrimawModel.LAYER,
                com.projectzero.client.mob.TrimawModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.VarghastModel.LAYER,
                com.projectzero.client.mob.VarghastModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.NithrakRig.HEAD, com.projectzero.client.mob.NithrakRig::createHead);
        event.registerLayerDefinition(com.projectzero.client.mob.NithrakRig.BODY0, com.projectzero.client.mob.NithrakRig::createBody0);
        event.registerLayerDefinition(com.projectzero.client.mob.NithrakRig.BODY1, com.projectzero.client.mob.NithrakRig::createBody1);
        event.registerLayerDefinition(com.projectzero.client.mob.NithrakRig.BODY2, com.projectzero.client.mob.NithrakRig::createBody2);
        event.registerLayerDefinition(com.projectzero.client.mob.NithrakRig.CLAW, com.projectzero.client.mob.NithrakRig::createClaw);
        event.registerLayerDefinition(com.projectzero.client.mob.NithrakRig.TAIL, com.projectzero.client.mob.NithrakRig::createTail);
        event.registerLayerDefinition(com.projectzero.client.mob.GlasswingModel.LAYER, com.projectzero.client.mob.GlasswingModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.RainmaneRig.HEAD, com.projectzero.client.mob.RainmaneRig::createHead);
        event.registerLayerDefinition(com.projectzero.client.mob.RainmaneRig.BODY, com.projectzero.client.mob.RainmaneRig::createBody);
        event.registerLayerDefinition(com.projectzero.client.mob.RainmaneRig.LEG, com.projectzero.client.mob.RainmaneRig::createLeg);
        event.registerLayerDefinition(com.projectzero.client.mob.RainmaneRig.TAIL, com.projectzero.client.mob.RainmaneRig::createTail);
        event.registerLayerDefinition(com.projectzero.client.mob.RainmaneRig.PEARL, com.projectzero.client.mob.RainmaneRig::createPearl);
        event.registerLayerDefinition(com.projectzero.client.mob.JormungandRig.HEAD, com.projectzero.client.mob.JormungandRig::createHead);
        event.registerLayerDefinition(com.projectzero.client.mob.JormungandRig.BODY, com.projectzero.client.mob.JormungandRig::createBody);
        event.registerLayerDefinition(com.projectzero.client.mob.JormungandRig.RUNE, com.projectzero.client.mob.JormungandRig::createRune);
        event.registerLayerDefinition(com.projectzero.client.mob.JormungandRig.ISLE, com.projectzero.client.mob.JormungandRig::createIsle);
        event.registerLayerDefinition(com.projectzero.client.mob.JormungandRig.FIN, com.projectzero.client.mob.JormungandRig::createFin);
        event.registerLayerDefinition(com.projectzero.client.mob.JormungandRig.TAIL, com.projectzero.client.mob.JormungandRig::createTail);
        event.registerLayerDefinition(com.projectzero.client.mob.CharybdisRig.LIP, com.projectzero.client.mob.CharybdisRig::createLip);
        event.registerLayerDefinition(com.projectzero.client.mob.CharybdisRig.TEETH, com.projectzero.client.mob.CharybdisRig::createTeeth);
        event.registerLayerDefinition(com.projectzero.client.mob.CharybdisRig.GULLET, com.projectzero.client.mob.CharybdisRig::createGullet);
        event.registerLayerDefinition(com.projectzero.client.mob.CharybdisRig.MANTLE, com.projectzero.client.mob.CharybdisRig::createMantle);
        event.registerLayerDefinition(com.projectzero.client.mob.CharybdisRig.WRECK, com.projectzero.client.mob.CharybdisRig::createWreck);
        event.registerLayerDefinition(com.projectzero.client.mob.CharybdisRig.EYE, com.projectzero.client.mob.CharybdisRig::createEye);
        event.registerLayerDefinition(com.projectzero.client.mob.CharybdisRig.ARM, com.projectzero.client.mob.CharybdisRig::createArm);
        event.registerLayerDefinition(com.projectzero.client.mob.CharybdisRig.CLUB, com.projectzero.client.mob.CharybdisRig::createClub);
        event.registerLayerDefinition(com.projectzero.client.mob.CharybdisRig.STONE, com.projectzero.client.mob.CharybdisRig::createStone);
        event.registerLayerDefinition(com.projectzero.client.mob.TrainingDummyModel.LAYER,
                com.projectzero.client.mob.TrainingDummyModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.MonolithGiantModel.LAYER,
                com.projectzero.client.mob.MonolithGiantModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.SkyridgeColossusModel.LAYER,
                com.projectzero.client.mob.SkyridgeColossusModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.DuskElfModel.HEXWEAVER,
                com.projectzero.client.mob.DuskElfModel::createHexweaverLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.DuskElfModel.WARDEN,
                com.projectzero.client.mob.DuskElfModel::createWardenLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.DuskElfModel.SPELLBLADE,
                com.projectzero.client.mob.DuskElfModel::createSpellbladeLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.CrystalGnawerModel.LAYER,
                com.projectzero.client.mob.CrystalGnawerModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.LanternCrawlerModel.LAYER,
                com.projectzero.client.mob.LanternCrawlerModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.SilkfangBroodModel.LAYER,
                com.projectzero.client.mob.SilkfangBroodModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.LoomMatronModel.LAYER,
                com.projectzero.client.mob.LoomMatronModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.TuskedRampagerModel.LAYER,
                com.projectzero.client.mob.TuskedRampagerModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.GravemothModel.LAYER,
                com.projectzero.client.mob.GravemothModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.ScalekinWarriorModel.LAYER,
                com.projectzero.client.mob.ScalekinWarriorModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.ScalekinSpitterModel.LAYER,
                com.projectzero.client.mob.ScalekinSpitterModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.ScalekinBroodPriestModel.LAYER,
                com.projectzero.client.mob.ScalekinBroodPriestModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.VowlessSwornModel.LAYER,
                com.projectzero.client.mob.VowlessSwornModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.VowlessLancerModel.LAYER,
                com.projectzero.client.mob.VowlessLancerModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.VowlessBanneretModel.LAYER,
                com.projectzero.client.mob.VowlessBanneretModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.RimeHuskModel.LAYER,
                com.projectzero.client.mob.RimeHuskModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.SaltWalkerModel.LAYER,
                com.projectzero.client.mob.SaltWalkerModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.WargModel.LAYER,
                com.projectzero.client.mob.WargModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.YoungWyvernModel.LAYER,
                com.projectzero.client.mob.YoungWyvernModel::createBodyLayer);
        event.registerLayerDefinition(com.projectzero.client.mob.WyrmRigs.GLOOMHOLLOW_WYVERN.layer(), com.projectzero.client.mob.WyrmRigs::createGloomhollowWyvern);
        event.registerLayerDefinition(com.projectzero.client.mob.WyrmRigs.REEDMIRE_WYVERN.layer(), com.projectzero.client.mob.WyrmRigs::createReedmireWyvern);
        event.registerLayerDefinition(com.projectzero.client.mob.WyrmRigs.RIMECREST_WYVERN.layer(), com.projectzero.client.mob.WyrmRigs::createRimecrestWyvern);
        event.registerLayerDefinition(com.projectzero.client.mob.WyrmRigs.CRAGBACK_DRAKE.layer(), com.projectzero.client.mob.WyrmRigs::createCragbackDrake);
        event.registerLayerDefinition(com.projectzero.client.mob.WyrmRigs.CINDERHORN_DRAKE.layer(), com.projectzero.client.mob.WyrmRigs::createCinderhornDrake);
        event.registerLayerDefinition(com.projectzero.client.mob.ElderRigs.ASHKARRON.layer(), com.projectzero.client.mob.ElderRigs::createAshkarron);
        event.registerLayerDefinition(com.projectzero.client.mob.ElderRigs.MERROWGAST.layer(), com.projectzero.client.mob.ElderRigs::createMerrowgast);
        event.registerLayerDefinition(com.projectzero.client.mob.ElderRigs.CAELTHRAX.layer(), com.projectzero.client.mob.ElderRigs::createCaelthrax);
        event.registerLayerDefinition(com.projectzero.client.mob.ElderRigs.ISVARTH.layer(), com.projectzero.client.mob.ElderRigs::createIsvarth);
        event.registerLayerDefinition(com.projectzero.client.mob.WyrmRigs.HAILWING_DRAKE.layer(), com.projectzero.client.mob.WyrmRigs::createHailwingDrake);
        event.registerLayerDefinition(com.projectzero.client.mob.WyrmRigs.SERPENT_HEAD, com.projectzero.client.mob.WyrmRigs::createSerpentHead);
        event.registerLayerDefinition(com.projectzero.client.mob.WyrmRigs.SERPENT_SEGMENT, com.projectzero.client.mob.WyrmRigs::createSerpentSegment);
        event.registerLayerDefinition(com.projectzero.client.mob.BriarholdModel.LAYER,
                com.projectzero.client.mob.BriarholdModel::createBodyLayer);
    }

    /** Monsters carry magic circles on their weapons (§38). */
    private static <T extends net.minecraft.world.entity.LivingEntity, M extends net.minecraft.client.model.EntityModel<T>> void addGlyphLayer(LivingEntityRenderer<T, M> renderer) {
        renderer.addLayer(new com.projectzero.client.magic.glyph.GlyphWeaponLayer<>(renderer));
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (EntityType<?> type : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE) {
            if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(ProjectZero.MOD_ID)
                    && Minecraft.getInstance().getEntityRenderDispatcher().renderers.get(type) instanceof LivingEntityRenderer<?, ?> renderer) addGlyphLayer(renderer);
        }
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getPlayerSkin(skin) instanceof PlayerRenderer renderer) {
                com.projectzero.client.anim.PlayerAnimEvents.install(renderer, event.getEntityModels(), skin == PlayerSkin.Model.SLIM);
                GauntletLayer gauntlets = new GauntletLayer(renderer, event.getEntityModels(), skin == PlayerSkin.Model.SLIM);
                if (!com.projectzero.client.anim.PlayerAnimEvents.addLayerBeforeArmor(renderer, gauntlets)) {
                    renderer.addLayer(gauntlets);
                }
                renderer.addLayer(new com.projectzero.client.manners.FaceLayer<>(renderer));
                renderer.addLayer(new BackpackLayer(renderer, event.getEntityModels(), skin == PlayerSkin.Model.SLIM));
                renderer.addLayer(new com.projectzero.client.magic.MageGarbLayer(renderer, event.getEntityModels()));
            }
        }
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            com.projectzero.mobs.flight.Downdraft.foam = com.projectzero.client.mob.WaterFoam::add;
            MenuScreens.register(ModMenus.ACCESSORIES.get(), AccessoryScreen::new);
            MenuScreens.register(ModMenus.BACKPACK.get(), BackpackScreen::new);
            MenuScreens.register(ModMenus.WYVERN_INVENTORY.get(), com.projectzero.client.mount.WyvernInventoryScreen::new);
            MenuScreens.register(ModMenus.GUILD_CHEST.get(), GuildChestScreen::new);
            // Vessel: 0 when empty, (tier + 1) / 10 with a shard inside. Picks shard_vessel_t<tier>.
            ItemProperties.register(ModItems.SHARD_VESSEL.get(), ProjectZero.id("fill"), (stack, level, entity, seed) -> {
                ShardCharge charge = ShardCharge.get(stack);
                return charge.hasShard() ? (charge.tier() + 1) / 10F : 0F;
            });
            // Catalysts: the socketed core gem's element picks that element's 3D wand or staff (catalyst_models.py).
            for (var cat : java.util.List.of(ModItems.APPRENTICE_WAND.get(), ModItems.APPRENTICE_STAFF.get())) {
                ItemProperties.register(cat, ProjectZero.id("core"), (stack, level, entity, seed) -> {
                    com.projectzero.magic.MagicElement core = com.projectzero.magic.CoreGemItem.coreOf(stack);
                    return core == null ? 0F : (core.ordinal() + 1) / 10F;
                });
            }
            // Charged shards: tier / 10. Picks awakening_shard_t<tier>.
            ItemProperties.register(ModItems.AWAKENING_SHARD.get(), ProjectZero.id("tier"), (stack, level, entity, seed) -> {
                Integer tier = stack.get(ModDataComponents.SHARD_CHARGE_TIER.get());
                return tier == null ? 0F : tier / 10F;
            });
            // Bounty slip: 0 unstamped, 1 stamped. TODO(claude-art): stamped slip sprite.
            ItemProperties.register(ModItems.BOUNTY_SLIP.get(), ProjectZero.id("stamped"), (stack, level, entity, seed) ->
                    com.projectzero.association.board.BountySlipItem.isStamped(stack) ? 1F : 0F);
            var blocking = net.minecraft.resources.ResourceLocation.withDefaultNamespace("blocking");
            for (var shield : java.util.List.of(ModItems.BUCKLER.get(), ModItems.ROUND_SHIELD.get(),
                    ModItems.KITE_SHIELD.get(), ModItems.TOWER_SHIELD.get(), ModItems.MIRRORWALL.get())) {
                ItemProperties.register(shield, blocking, (stack, level, entity, seed) -> {
                    if (!(entity instanceof net.minecraft.world.entity.LivingEntity living)) return 0F;
                    boolean using = living.isUsingItem() && living.getUseItem().getItem() == stack.getItem();
                    boolean guarding = living == net.minecraft.client.Minecraft.getInstance().player
                            && com.projectzero.client.ClientGuardHandler.isGuarding();
                    return using || guarding ? 1F : 0F;
                });
            }
        });
    }
}
