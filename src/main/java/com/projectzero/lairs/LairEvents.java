package com.projectzero.lairs;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.registry.ModBlocks;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Forge events and {@code /pz lair test <lord>} command for the reusable lair framework (§22d).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LairEvents {
    private LairEvents() {}

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sLevel)) return;
        CompoundTag data = mob.getPersistentData();
        if (!data.contains(LairHeartBlockEntity.LAIR_HEART_X)) return;

        BlockPos heartPos = new BlockPos(
                data.getInt(LairHeartBlockEntity.LAIR_HEART_X),
                data.getInt(LairHeartBlockEntity.LAIR_HEART_Y),
                data.getInt(LairHeartBlockEntity.LAIR_HEART_Z));
        if (sLevel.getBlockEntity(heartPos) instanceof LairHeartBlockEntity heart) {
            heart.onLordKilled(sLevel, mob);
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("lair")
                        .then(Commands.literal("mistfall")
                                .executes(ctx -> buildMistfallCaveTest(ctx.getSource())))
                        .then(Commands.literal("test")
                                .then(Commands.argument("lord", StringArgumentType.greedyString())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                List.of("projectzero:riftbound_sentinel", "projectzero:houzhan",
                                                        "projectzero:spore_mother", "projectzero:orc_warboss",
                                                        "projectzero:old_mossback", "projectzero:monolith_giant",
                                                        "projectzero:skyridge_colossus", "projectzero:varghast", "projectzero:trimaw", "projectzero:nithrak", "projectzero:glasswing", "projectzero:rainmane",
                                                        "projectzero:mire_hydra", "projectzero:marblewidow",
                                                        "projectzero:mismane", "projectzero:dawnantler", "projectzero:goldhide", "projectzero:needlequeen",
                                                        "projectzero:ninelamp", "projectzero:stormroc", "projectzero:rime_jarl", "projectzero:vyre"), b))
                                        .executes(ctx -> buildTestArena(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "lord")))))));
    }

    /** Places Mistfall Cave + Pillar Way bridge south of the player for immediate staging tests. */
    private static int buildMistfallCaveTest(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition().offset(0, 0, com.projectzero.mobs.ape.ApeRules.CAVE_RADIUS + 6);
        BlockPos heart = com.projectzero.mobs.ape.HouzhanArena.buildMistfallCave(level, center);
        source.sendSuccess(() -> Component.literal("Built Mistfall Cave lair at " + center.toShortString()
                + " (heart " + heart.toShortString() + ", cave mouth faces north)."), false);
        return 1;
    }

    /** Places a bare flat stone test arena with a {@link LairHeartBlock} and 4 seal-marker gates. */
    private static int buildTestArena(CommandSourceStack source, String lordRaw) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        String trimmed = lordRaw.trim();
        ResourceLocation lordId = trimmed.contains(":")
                ? ResourceLocation.tryParse(trimmed)
                : ProjectZero.id(trimmed);
        if (lordId == null || !ForgeRegistries.ENTITY_TYPES.containsKey(lordId)) {
            source.sendFailure(Component.literal("Unknown entity id for lair test: " + lordRaw));
            return 0;
        }

        if (lordId.equals(ProjectZero.id("mire_hydra"))) {
            BlockPos center = player.blockPosition().offset(0, 0, com.projectzero.mobs.hydra.HydraRules.ARENA_RADIUS + 6).below();
            com.projectzero.worldgen.MireHydraTemplePiece.buildTemple(level, center);
            source.sendSuccess(() -> Component.literal("Built Mire Hydra drowned temple test arena at "
                    + center.toShortString() + " (heart " + center.above().toShortString() + ")."), false);
            return 1;
        }
        if (lordId.equals(ProjectZero.id("marblewidow"))) {
            BlockPos center = player.blockPosition().offset(0, 0, com.projectzero.myth.marblewidow.MarblewidowRules.ARENA_RADIUS + 6).below();
            com.projectzero.worldgen.MarblewidowGardenPiece.buildGarden(level, center);
            source.sendSuccess(() -> Component.literal("Built Marblewidow sculpture garden test arena at "
                    + center.toShortString() + " (heart " + center.above().toShortString() + ")."), false);
            return 1;
        }
        if (lordId.equals(ProjectZero.id("mismane"))) {
            BlockPos center = player.blockPosition().offset(0, 0, com.projectzero.myth.mismane.MismaneRules.ARENA_RADIUS + 6).below();
            com.projectzero.worldgen.MismaneDenPiece.buildDen(level, center);
            source.sendSuccess(() -> Component.literal("Built Mismane den test arena at "
                    + center.toShortString() + " (heart " + center.above().toShortString() + ")."), false);
            return 1;
        }

        // Spacious test arena widened to at least 70% of ArenaRules.BIOME_LORD_DEFAULT_RADIUS (§26e).
        int r = ArenaRules.minClearedGroundRadius(ArenaRules.BIOME_LORD_DEFAULT_RADIUS);
        BlockPos center = player.blockPosition().offset(0, 0, r + 4).below();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                BlockPos floor = center.offset(dx, 0, dz);
                level.setBlock(floor, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 3);
                boolean rim = Math.abs(dx) == r || Math.abs(dz) == r;
                boolean gate = (Math.abs(dx) == r && Math.abs(dz) <= 2) || (Math.abs(dz) == r && Math.abs(dx) <= 2);
                for (int dy = 1; dy <= 14; dy++) {
                    BlockPos p = floor.above(dy);
                    if (rim && !gate && dy <= 8) {
                        level.setBlock(p, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 3);
                    } else {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }

        List<BlockPos> seals = new ArrayList<>();
        for (int s = -2; s <= 2; s++) {
            for (int dy = 1; dy <= 7; dy++) {
                seals.add(center.offset(s, dy, -r));
                seals.add(center.offset(s, dy, r));
                seals.add(center.offset(-r, dy, s));
                seals.add(center.offset(r, dy, s));
            }
        }
        for (BlockPos sp : seals) {
            level.setBlock(sp, ModBlocks.LAIR_SEAL_MARKER.get().defaultBlockState(), 3);
        }

        BlockPos heartPos = center.above();
        level.setBlock(heartPos, ModBlocks.LAIR_HEART.get().defaultBlockState(), 3);
        if (level.getBlockEntity(heartPos) instanceof LairHeartBlockEntity heart) {
            heart.configure(lordId, GateRank.B, ArenaRules.BIOME_LORD_DEFAULT_RADIUS, seals);
        }

        source.sendSuccess(() -> Component.literal("Built lair test arena for " + lordId + " at " + heartPos.toShortString()), false);
        return 1;
    }
}
