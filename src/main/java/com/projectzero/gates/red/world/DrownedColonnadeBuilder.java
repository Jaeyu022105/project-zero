package com.projectzero.gates.red.world;

import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.gates.red.MuralTabletBlock;
import com.projectzero.gates.red.RedGateRules;
import com.projectzero.gates.red.RedGateSavedData;
import com.projectzero.gates.red.RedWorldDefinition;
import com.projectzero.gates.red.mob.BrineLancerEntity;
import com.projectzero.gates.red.mob.GullWraithEntity;
import com.projectzero.gates.red.mob.HollowChoristerEntity;
import com.projectzero.gates.red.mob.LastMagistrateEntity;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;

/**
 * Generates **The Drowned Colonnade** (fallen civilization: **the Aurelline**) from modular pieces
 * inside a dedicated {@code projectzero:red_gate} region slot (§9, ROADMAP item 14).
 */
public final class DrownedColonnadeBuilder {
    private DrownedColonnadeBuilder() {}

    public static void buildAndPopulate(ServerLevel level, RedGateSavedData.RedGateRecord rec, RedWorldDefinition def) {
        BlockPos origin = rec.regionOrigin();
        int radius = Math.max(150, Math.min(240, def.radius()));
        RedWorldPalette pal = RedWorldPalette.byId(def.palette());
        RandomSource rng = RandomSource.create(rec.slot * 9187L + 0xA02E11L);

        // 1. Shallow turquoise lagoon sea, sand bars, arrival plinth, and outer fog wall ring
        LagoonTerrainPiece.build(level, origin, radius, pal);

        // 2. Broken arched aqueducts & bridges over the lagoon channels
        AqueductBridgePiece.build(level, origin.offset(-26, 0, 20), 66, 9, true, true, pal);
        AqueductBridgePiece.build(level, origin.offset(6, 0, -28), 62, 6, false, false, pal);
        AqueductBridgePiece.build(level, origin.offset(-54, 0, -18), 44, 8, false, true, pal);

        // 3. Sunken colonnades half-submerged in the lagoon
        BlockPos colCentral = origin.offset(0, 0, 26);
        BlockPos colWest = origin.offset(-42, 1, 35); // Also shelters the Wardens' camp!
        BlockPos colEast = origin.offset(38, 0, -24);
        SunkenColonnadePiece.build(level, colCentral, 4, 4, pal);
        SunkenColonnadePiece.build(level, colWest, 3, 3, pal);
        SunkenColonnadePiece.build(level, colEast, 3, 4, pal);

        // 4. Terraced cliff city with waterfalls & High Hall throne arena on the northern side
        BlockPos cliffBase = origin.offset(0, 0, -76);
        BlockPos hallCenter = TerracedCliffCityPiece.build(level, cliffBase, pal);

        // 5. Colossal tree grown straight through a ruined marble temple
        BlockPos templePos = origin.offset(52, 2, 18);
        ColossalTempleTreePiece.build(level, templePos, pal);

        // 6. Floating fragments of the old city hanging in the sky
        FloatingFragmentsPiece.build(level, origin.offset(-34, 34, -10), 8, true, pal);
        FloatingFragmentsPiece.build(level, origin.offset(44, 40, -46), 7, false, pal);
        FloatingFragmentsPiece.build(level, origin.offset(12, 36, 52), 6, true, pal);

        // 7. Great stone wheels overgrown with vines
        StoneWheelPiece.build(level, origin.offset(-18, 0, 68), 9, true, pal);
        StoneWheelPiece.build(level, origin.offset(34, 0, 62), 8, false, pal);
        StoneWheelPiece.build(level, origin.offset(-68, 0, 8), 10, false, pal);

        // 8. One Sealed Vault guarded by a mini-boss
        BlockPos vaultPos = origin.offset(-62, 1, -42);
        BlockPos vaultGuardPos = SealedVaultPiece.build(level, vaultPos, rec.rank, pal, rng);

        // 9. Six Aurelline Mural Tablets placed at key landmarks (6 placeholder lang keys TODO(claude-text))
        BlockPos[] muralSpots = {
                origin.offset(0, 2, 98),           // Arrival dock approach
                colCentral.offset(0, 1, 8),        // Central Sunken Colonnade
                colWest.offset(0, 1, 4),           // West Ruins / Wardens' Camp
                templePos.offset(0, 1, 9),         // Colossal Temple Tree
                colEast.offset(0, 1, 6),           // Eastern Colonnade
                cliffBase.offset(0, 9, 4)          // Cliff City first terrace
        };
        for (int i = 0; i < muralSpots.length; i++) {
            level.setBlock(muralSpots[i], ModBlocks.MURAL_TABLET.get().defaultBlockState()
                    .setValue(MuralTabletBlock.INDEX, i), Block.UPDATE_CLIENTS);
        }

        // 10. Rank-scaled loot caches scattered across the ruins
        RedGateLoot.placeCache(level, colCentral.offset(4, 1, -4), rec.rank, false, rng);
        RedGateLoot.placeCache(level, templePos.offset(5, 1, -5), rec.rank, false, rng);
        RedGateLoot.placeCache(level, colEast.offset(-4, 1, -3), rec.rank, false, rng);
        RedGateLoot.placeCache(level, cliffBase.offset(-10, 19, -16), rec.rank, false, rng);

        // Save landmark positions on the RedGateRecord
        rec.arrivalPos = origin.offset(0, 2, 105);
        rec.wardensCampPos = colWest.offset(0, 1, 0);
        rec.vaultPos = vaultPos;
        rec.bossHallPos = hallCenter;

        // Register authoritative Red World bounds (perimeter wall, floor seal, sky ceiling, build cap).
        com.projectzero.instance.InstanceProtectionService.registerRedWorldBounds(
                level, rec.slot, origin, radius, rec.arrivalPos);

        // 11. Populate Aurelline mobs across the lagoon, colonnades, temple, and cliff approach
        populateMobs(level, rec, origin, colCentral, templePos, colEast, cliffBase, vaultGuardPos, rng);

        // 12. Spawn The Last Magistrate on the High Hall throne
        spawnMagistrate(level, rec, hallCenter);
    }

    private static void populateMobs(ServerLevel level, RedGateSavedData.RedGateRecord rec,
                                     BlockPos origin, BlockPos colCentral, BlockPos templePos,
                                     BlockPos colEast, BlockPos cliffBase, BlockPos vaultGuardPos, RandomSource rng) {
        GateRank mobRank = rec.rank;
        int mobLv = mobRank.minLevel() + Math.max(1, (mobRank.maxLevel() - mobRank.minLevel()) / 2);

        // Hollow Choristers at colonnades, temple, and cliff terraces
        BlockPos[] choristerSpots = {
                colCentral.offset(-5, 1, -2), colCentral.offset(5, 1, 3),
                templePos.offset(-6, 1, 3), templePos.offset(6, 1, -2),
                colEast.offset(0, 1, -4),
                cliffBase.offset(-8, 9, 0), cliffBase.offset(8, 19, -14)
        };
        for (BlockPos p : choristerSpots) {
            HollowChoristerEntity m = ModEntities.HOLLOW_CHORISTER.get().create(level);
            if (m != null) {
                m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, rng.nextFloat() * 360F, 0F);
                m.setPersistenceRequired();
                m.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.EVENT, null);
                MobScaling.apply(m, mobRank, mobLv);
                level.addFreshEntity(m);
            }
        }

        // Brine Lancers wading in lagoon shallows & aqueduct crossings
        BlockPos[] lancerSpots = {
                origin.offset(-14, 1, 56), origin.offset(16, 1, 48),
                origin.offset(-20, 1, 10), origin.offset(24, 1, 2),
                origin.offset(-12, 1, -34), origin.offset(18, 1, -42),
                origin.offset(-48, 1, -18), origin.offset(32, 1, 30)
        };
        for (BlockPos p : lancerSpots) {
            BrineLancerEntity m = ModEntities.BRINE_LANCER.get().create(level);
            if (m != null) {
                m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, rng.nextFloat() * 360F, 0F);
                m.setPersistenceRequired();
                m.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.EVENT, null);
                MobScaling.apply(m, mobRank, mobLv);
                level.addFreshEntity(m);
            }
        }

        // Gull-wraiths patrolling the skies above the lagoon
        BlockPos[] gullSpots = {
                origin.offset(-26, 14, 72), origin.offset(28, 16, 44),
                origin.offset(0, 18, 0), origin.offset(-30, 16, -24),
                origin.offset(36, 15, -12), origin.offset(0, 20, -56)
        };
        for (BlockPos p : gullSpots) {
            GullWraithEntity m = ModEntities.GULL_WRAITH.get().create(level);
            if (m != null) {
                m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, rng.nextFloat() * 360F, 0F);
                m.setPersistenceRequired();
                m.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.EVENT, null);
                MobScaling.apply(m, mobRank, mobLv);
                level.addFreshEntity(m);
            }
        }

        // Sealed Vault mini-boss: Aurelline Vault Warden (empowered Hollow Chorister + two Brine Lancer guards)
        HollowChoristerEntity miniBoss = ModEntities.HOLLOW_CHORISTER.get().create(level);
        if (miniBoss != null) {
            miniBoss.moveTo(vaultGuardPos.getX() + 0.5, vaultGuardPos.getY(), vaultGuardPos.getZ() + 0.5, 0F, 0F);
            miniBoss.setPersistenceRequired();
            miniBoss.finalizeSpawn(level, level.getCurrentDifficultyAt(vaultGuardPos), MobSpawnType.EVENT, null);
            MobScaling.apply(miniBoss, RedGateRules.bossRankFor(mobRank), mobLv + 6);
            AttributeInstance hp = miniBoss.getAttribute(Attributes.MAX_HEALTH);
            if (hp != null) {
                hp.setBaseValue(hp.getBaseValue() * 2.2);
                miniBoss.setHealth(miniBoss.getMaxHealth());
            }
            miniBoss.setCustomName(Component.literal("Vault Canticle Warden").withStyle(ChatFormatting.GOLD));
            miniBoss.setCustomNameVisible(true);
            level.addFreshEntity(miniBoss);
        }
        for (int sx : new int[]{-3, 3}) {
            BrineLancerEntity guard = ModEntities.BRINE_LANCER.get().create(level);
            if (guard != null) {
                BlockPos gp = vaultGuardPos.offset(sx, 0, 1);
                guard.moveTo(gp.getX() + 0.5, gp.getY(), gp.getZ() + 0.5, 0F, 0F);
                guard.setPersistenceRequired();
                guard.finalizeSpawn(level, level.getCurrentDifficultyAt(gp), MobSpawnType.EVENT, null);
                MobScaling.apply(guard, mobRank, mobLv + 2);
                level.addFreshEntity(guard);
            }
        }
    }

    public static void spawnMagistrate(ServerLevel level, RedGateSavedData.RedGateRecord rec, BlockPos hallCenter) {
        LastMagistrateEntity boss = ModEntities.LAST_MAGISTRATE.get().create(level);
        if (boss == null) return;
        BlockPos thronePos = hallCenter.offset(0, 1, -8);
        boss.moveTo(thronePos.getX() + 0.5, thronePos.getY(), thronePos.getZ() + 0.5, 0F, 0F);
        boss.setPersistenceRequired();
        boss.finalizeSpawn(level, level.getCurrentDifficultyAt(thronePos), MobSpawnType.EVENT, null);
        boss.configureForRedGate(rec.slot, hallCenter, rec.rank);
        level.addFreshEntity(boss);
        rec.bossUuid = boss.getUUID();
    }
}
