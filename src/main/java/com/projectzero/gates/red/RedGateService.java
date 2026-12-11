package com.projectzero.gates.red;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateBlock;
import com.projectzero.gates.GateBlockEntity;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateRules;
import com.projectzero.gates.GateService;
import com.projectzero.gates.GateSize;
import com.projectzero.gates.red.mob.LastMagistrateEntity;
import com.projectzero.gates.red.world.DrownedColonnadeBuilder;
import com.projectzero.guilds.GuildService;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModItems;
import com.projectzero.story.StoryService;
import com.projectzero.titles.MilestoneTracker;
import com.projectzero.towers.boss.FloorBossController;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side orchestrator for Red Gate Worlds ({@code projectzero:red_gate}, DESIGN-DOCUMENT.md §9).
 * Manages spawning red rifts, generating world regions on first entry, keeping exits sealed until the
 * world's boss dies, running {@link FloorBossController} for The Last Magistrate's 3 bars, and returning
 * players on exit or death.
 */
public final class RedGateService {
    private RedGateService() {}

    public static final ResourceKey<Level> RED_GATE =
            ResourceKey.create(Registries.DIMENSION, ProjectZero.id("red_gate"));

    private static final String RETURN_KEY = ProjectZero.MOD_ID + ":red_gate_return";
    public static final String ACTIVE_RED_SLOT_KEY = ProjectZero.MOD_ID + ":active_red_slot";

    /** Active 3-bar FloorBossController instances keyed by Red Gate slot. */
    private static final Map<Integer, FloorBossController> CONTROLLERS_BY_SLOT = new ConcurrentHashMap<>();
    /** Fast boss UUID -> FloorBossController lookup for damage interception. */
    private static final Map<UUID, FloorBossController> CONTROLLERS_BY_BOSS = new ConcurrentHashMap<>();
    /** Tracks which players already received the approach warning for a given red gate anchor. */
    private static final Map<BlockPos, Set<UUID>> APPROACH_WARNED = new ConcurrentHashMap<>();

    public static void clearRuntimeState() {
        CONTROLLERS_BY_SLOT.clear();
        CONTROLLERS_BY_BOSS.clear();
        APPROACH_WARNED.clear();
    }

    public static @Nullable FloorBossController controllerForBoss(UUID bossId) {
        return CONTROLLERS_BY_BOSS.get(bossId);
    }

    /** Spawns a Red Gate rift in {@code originLevel} linked to a new region in {@code projectzero:red_gate}. */
    public static @Nullable RedGateSavedData.RedGateRecord spawnRedGate(
            ServerLevel originLevel, BlockPos basePos, GateRank rank, GateSize size,
            boolean alongX, @Nullable String forcedWorldId, @Nullable String storyId, @Nullable UUID ownerUuid) {
        MinecraftServer server = originLevel.getServer();
        ServerLevel redLevel = server.getLevel(RED_GATE);
        if (redLevel == null) {
            ProjectZero.LOGGER.error("Missing projectzero:red_gate dimension!");
            return null;
        }
        RedWorldDefinition world = (forcedWorldId != null && !forcedWorldId.isBlank())
                ? RedWorldRegistry.byId(forcedWorldId)
                : RedWorldRegistry.pickRandom(originLevel.getRandom());
        if (world == null) world = RedWorldRegistry.pickRandom(originLevel.getRandom());

        RedGateSavedData data = RedGateSavedData.get(redLevel);
        RedGateSavedData.RedGateRecord rec = data.allocate(
                world.id(), rank, size, originLevel.dimension().location(), basePos, alongX);
        if (storyId != null && !storyId.isEmpty()) rec.storyId = storyId;
        if (ownerUuid != null) rec.ownerUuid = ownerUuid;
        data.setDirty();

        int pw = size.portalWidth();
        int ph = size.portalHeight();
        long now = originLevel.getGameTime();

        BlockState portalState = ModBlocks.GATE_PORTAL.get().defaultBlockState()
                .setValue(GateBlock.RANK, rank)
                .setValue(GateBlock.EXIT, false)
                .setValue(GateBlock.SEA, false)
                .setValue(GateBlock.BROKEN, false)
                .setValue(GateBlock.RED, true);

        for (int w = -1; w <= pw; w++) {
            for (int h = 0; h <= ph; h++) {
                BlockPos p = alongX ? basePos.offset(w, h, 0) : basePos.offset(0, h, w);
                boolean inside = w >= 0 && w < pw && h < ph;
                if (inside) {
                    originLevel.setBlock(p, portalState, Block.UPDATE_ALL);
                    if (originLevel.getBlockEntity(p) instanceof GateBlockEntity be) {
                        be.configure(rank, size, now, -1, basePos);
                        be.configureRedGate(rec.slot, world.id());
                    }
                } else if (!originLevel.getBlockState(p).isAir()
                        && originLevel.getBlockState(p).getDestroySpeed(originLevel, p) >= 0) {
                    originLevel.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        originLevel.playSound(null, basePos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 0.55F);
        return rec;
    }

    /** Sends the anomalous approach warning when a player approaches a Red Gate rift. */
    public static void tickRedGateApproach(ServerLevel level, BlockPos anchorPos) {
        if (level.getGameTime() % 20L != 0L) return;
        Set<UUID> warned = APPROACH_WARNED.computeIfAbsent(anchorPos.immutable(), k -> ConcurrentHashMap.newKeySet());
        AABB box = new AABB(anchorPos).inflate(RedGateRules.APPROACH_WARNING_RADIUS);
        for (ServerPlayer sp : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            if (warned.add(sp.getUUID())) {
                SystemNotices.system(sp, NoticeType.WARNING, Component.literal("ANOMALOUS GATE"),
                        Component.translatable("message.projectzero.red_gate.approach_warning")
                                .withStyle(ChatFormatting.RED), null);
            }
        }
    }

    /** Enters a Red Gate portal, generating the world region on first entry and trapping the exit until the boss dies. */
    public static void onEnterRedGate(ServerPlayer player, BlockPos anchorPos, GateBlockEntity anchorBe) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        ServerLevel redLevel = server.getLevel(RED_GATE);
        if (redLevel == null) return;

        RedGateSavedData data = RedGateSavedData.get(redLevel);
        RedGateSavedData.RedGateRecord rec = anchorBe.redSlot() >= 0 ? data.record(anchorBe.redSlot()) : null;
        if (rec == null) {
            rec = data.allocate(
                    anchorBe.redWorldId().isEmpty() ? RedWorldRegistry.DROWNED_COLONNADE : anchorBe.redWorldId(),
                    anchorBe.rank(), anchorBe.size(), player.serverLevel().dimension().location(),
                    anchorPos, GateService.detectAlongX(player.serverLevel(), anchorPos));
            anchorBe.configureRedGate(rec.slot, rec.worldId);
        }

        if (rec.bossDefeated) {
            SystemNotices.system(player, NoticeType.WARNING,
                    Component.literal("This red gate has already collapsed.").withStyle(ChatFormatting.GRAY));
            return;
        }

        // Story red gate ownership check: belongs to one player and their party (guildmates/same owner).
        if (!rec.storyId.isEmpty() && rec.ownerUuid != null && !rec.ownerUuid.equals(player.getUUID())) {
            var ownerGuild = GuildService.guildOf(server, rec.ownerUuid);
            var myGuild = GuildService.guildOf(player);
            boolean sameParty = ownerGuild != null && myGuild != null && ownerGuild.id().equals(myGuild.id());
            if (!sameParty && !player.hasPermissions(2)) {
                SystemNotices.system(player, NoticeType.WARNING,
                        Component.literal("This anomalous gate is bound to another hunter's raid.").withStyle(ChatFormatting.RED));
                return;
            }
        }

        ensureBuilt(redLevel, data, rec);
        saveReturnPoint(player, player.serverLevel().dimension().location(), anchorPos.above());
        player.getPersistentData().putInt(ACTIVE_RED_SLOT_KEY, rec.slot);

        BlockPos dest = rec.arrivalPos;
        player.teleportTo(redLevel, dest.getX() + 0.5, dest.getY() + 0.2, dest.getZ() + 0.5, 180.0F, 0.0F);
        player.getPersistentData().putLong(GateService.COOLDOWN_KEY, redLevel.getGameTime() + GateRules.PORTAL_COOLDOWN_TICKS);

        RedWorldDefinition def = RedWorldRegistry.byId(rec.worldId);
        Component worldTitle = def != null ? Component.translatable(def.nameKey()) : Component.literal("THE DROWNED COLONNADE");
        player.connection.send(new ClientboundSetTitleTextPacket(worldTitle.copy().withStyle(ChatFormatting.RED, ChatFormatting.BOLD)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.literal("RED GATE · Exit sealed until the sovereign falls").withStyle(ChatFormatting.GRAY)));

        // Close the overworld gate behind the player if this is Act III's scripted trap, and notify story!
        if ("story_red_gate_act3".equals(rec.storyId)) {
            closeOverworldRedGate(server, rec);
            com.projectzero.story.Act3RedGateController.onEnterStoryRedGate(player, redLevel, data, rec);
        } else {
            SystemNotices.system(player, NoticeType.WARNING, Component.literal("RED GATE"),
                    Component.translatable("message.projectzero.red_gate.approach_warning").withStyle(ChatFormatting.RED), null);
        }
        StoryService.onEnterRedGate(player, rec);
    }

    public static void ensureBuilt(ServerLevel redLevel, RedGateSavedData data, RedGateSavedData.RedGateRecord rec) {
        if (rec.built) return;
        RedWorldDefinition def = RedWorldRegistry.byId(rec.worldId);
        if (def == null) def = RedWorldRegistry.pickRandom(redLevel.getRandom());
        DrownedColonnadeBuilder.buildAndPopulate(redLevel, rec, def);
        rec.built = true;
        data.setDirty();
    }

    /** Server tick inside {@code projectzero:red_gate}: boss bars, High Hall intro, fog-wall ring, and weather. */
    public static void tickRedGateDimension(ServerLevel redLevel) {
        if (redLevel.players().isEmpty()) return;
        RedGateSavedData data = RedGateSavedData.get(redLevel);

        for (RedGateSavedData.RedGateRecord rec : data.all()) {
            if (!rec.built) continue;
            BlockPos origin = rec.regionOrigin();
            RedWorldDefinition def = RedWorldRegistry.byId(rec.worldId);
            int radius = rec.v2Chunked ? rec.worldRadius : (def != null ? def.radius() : RedGateRules.DEFAULT_WORLD_RADIUS);
            int regionWindow = Math.max(600, radius + 100);

            List<ServerPlayer> inRegion = new ArrayList<>();
            List<ServerPlayer> inHighHall = new ArrayList<>();
            for (ServerPlayer sp : redLevel.players()) {
                double dx = sp.getX() - origin.getX();
                double dz = sp.getZ() - origin.getZ();
                if (Math.abs(dx) <= regionWindow && Math.abs(dz) <= regionWindow) {
                    inRegion.add(sp);
                    // Soft fog-wall boundary pushback at radius - 4 so players stay inside the playable lagoon.
                    double dist = Math.hypot(dx, dz);
                    if (dist > radius - 4.0 && !sp.isSpectator() && !sp.getAbilities().instabuild) {
                        double nx = dx / dist, nz = dz / dist;
                        sp.setDeltaMovement(-nx * 0.45, 0.15, -nz * 0.45);
                        sp.hurtMarked = true;
                        if (redLevel.getGameTime() % 40L == 0L) {
                            sp.displayClientMessage(Component.literal("The fog wall turns you back.")
                                    .withStyle(ChatFormatting.AQUA), true);
                        }
                    }
                    // High Hall proximity check
                    if (rec.bossHallPos.distSqr(sp.blockPosition()) <= 26.0 * 26.0
                            && Math.abs(sp.getY() - rec.bossHallPos.getY()) <= 10.0) {
                        inHighHall.add(sp);
                    }
                }
            }
            if (inRegion.isEmpty()) continue;

            // Stream chunks & lazily spawn nearby district mobs/vaults/boss in v2 worlds
            if (rec.v2Chunked) {
                DrownedColonnadeBuilder.tickStreamingAndSpawns(redLevel, data, rec, def, inRegion);
            }

            // High Hall first-entry System announcement for Act III & normal red gates
            if (!inHighHall.isEmpty() && !rec.bossDefeated && !rec.highHallAnnounced) {
                rec.highHallAnnounced = true;
                data.setDirty();
                for (ServerPlayer sp : inHighHall) {
                    SystemNotices.system(sp, NoticeType.GATE, Component.literal("HIGH HALL"),
                            Component.translatable("story.projectzero.act3.magistrate.enter_1").withStyle(ChatFormatting.RED), null);
                    SystemNotices.system(sp, NoticeType.GATE,
                            Component.translatable("story.projectzero.act3.magistrate.enter_2").withStyle(ChatFormatting.WHITE));
                }
            }

            // Manage FloorBossController for The Last Magistrate (3 health bars!)
            if (!rec.bossDefeated && rec.bossUuid != null) {
                FloorBossController ctrl = CONTROLLERS_BY_SLOT.get(rec.slot);
                Entity ent = redLevel.getEntity(rec.bossUuid);
                if (ctrl == null && ent instanceof LastMagistrateEntity boss && boss.isAlive()) {
                    ctrl = FloorBossController.forArenaBoss(
                            redLevel, "red_gate_" + rec.slot, rec.bossHallPos, 17.5, RedGateRules.MAGISTRATE_BARS, boss);
                    CONTROLLERS_BY_SLOT.put(rec.slot, ctrl);
                    CONTROLLERS_BY_BOSS.put(boss.getUUID(), ctrl);
                }
                if (ctrl != null) {
                    ctrl.tick(redLevel, inHighHall);
                    if (ctrl.isBossDefeated()) {
                        CONTROLLERS_BY_SLOT.remove(rec.slot);
                        CONTROLLERS_BY_BOSS.remove(ctrl.bossId());
                        onBossDefeated(redLevel, data, rec, inRegion);
                    }
                }
            }
        }
    }

    public static void onBossDefeated(ServerLevel redLevel, RedGateSavedData data,
                                      RedGateSavedData.RedGateRecord rec, List<ServerPlayer> inRegion) {
        if (rec.bossDefeated) return;
        rec.bossDefeated = true;
        data.setDirty();

        // Open exit rifts beside the boss throne AND at the arrival point!
        placeExitRift(redLevel, rec.bossHallPos.offset(0, 1, -3), rec.rank);
        placeExitRift(redLevel, rec.arrivalPos.offset(0, 0, 2), rec.rank);

        // Close the overworld red gate entrance
        closeOverworldRedGate(redLevel.getServer(), rec);

        // Drop boss Awakening Shards at the High Hall center
        ItemEntity shards = new ItemEntity(redLevel, rec.bossHallPos.getX() + 0.5, rec.bossHallPos.getY() + 1.0,
                rec.bossHallPos.getZ() + 0.5, new ItemStack(ModItems.AWAKENING_SHARD.get(), 2));
        shards.setDefaultPickUpDelay();
        redLevel.addFreshEntity(shards);

        for (ServerPlayer sp : inRegion) {
            MilestoneTracker.recordGateCleared(sp);
            GuildService.onGateCleared(sp, rec.rank);
            if ("story_red_gate_act3".equals(rec.storyId)) {
                SystemNotices.system(sp, NoticeType.QUEST, Component.literal("EXIT CONDITION MET"),
                        Component.translatable("story.projectzero.act3.magistrate.kill_1").withStyle(ChatFormatting.GOLD), null);
                SystemNotices.system(sp, NoticeType.QUEST,
                        Component.translatable("story.projectzero.act3.magistrate.kill_2").withStyle(ChatFormatting.AQUA));
            } else {
                SystemNotices.system(sp, NoticeType.GATE, Component.literal("RED GATE CLEARED"),
                        Component.literal("The Last Magistrate has fallen. Exit rifts have opened beside the throne and at arrival.")
                                .withStyle(ChatFormatting.GOLD), null);
            }
            sp.level().playSound(null, sp.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                    SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    private static void placeExitRift(ServerLevel level, BlockPos base, GateRank rank) {
        BlockState exitState = ModBlocks.GATE_PORTAL.get().defaultBlockState()
                .setValue(GateBlock.RANK, rank)
                .setValue(GateBlock.EXIT, true)
                .setValue(GateBlock.SEA, false)
                .setValue(GateBlock.BROKEN, false)
                .setValue(GateBlock.RED, true);
        for (int dx = 0; dx < 2; dx++) {
            for (int dy = 0; dy < 3; dy++) {
                level.setBlock(base.offset(dx, dy, 0), exitState, Block.UPDATE_ALL);
            }
        }
        level.playSound(null, base, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 1.2F);
    }

    public static void closeOverworldRedGate(MinecraftServer server, RedGateSavedData.RedGateRecord rec) {
        ServerLevel originLevel = server.getLevel(ResourceKey.create(Registries.DIMENSION, rec.originDim));
        if (originLevel == null) return;
        APPROACH_WARNED.remove(rec.gateAnchor);
        int pw = rec.size.portalWidth();
        int ph = rec.size.portalHeight();
        for (int w = -1; w <= pw; w++) {
            for (int h = -1; h <= ph; h++) {
                BlockPos p = rec.alongX ? rec.gateAnchor.offset(w, h, 0) : rec.gateAnchor.offset(0, h, w);
                if (originLevel.getBlockState(p).is(ModBlocks.GATE_PORTAL.get())) {
                    originLevel.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
    }

    public static void saveReturnPoint(ServerPlayer player, ResourceLocation dim, BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Dim", dim.toString());
        tag.putDouble("X", pos.getX() + 0.5);
        tag.putDouble("Y", pos.getY() + 0.1);
        tag.putDouble("Z", pos.getZ() + 0.5);
        player.getPersistentData().put(RETURN_KEY, tag);
    }

    public static void returnFromRedGate(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        CompoundTag tag = player.getPersistentData().getCompound(RETURN_KEY);
        ServerLevel target = server.overworld();
        double x = target.getSharedSpawnPos().getX() + 0.5;
        double y = target.getSharedSpawnPos().getY() + 1.0;
        double z = target.getSharedSpawnPos().getZ() + 0.5;
        if (tag.contains("Dim")) {
            ResourceLocation dimId = ResourceLocation.tryParse(tag.getString("Dim"));
            if (dimId != null) {
                ServerLevel saved = server.getLevel(ResourceKey.create(Registries.DIMENSION, dimId));
                if (saved != null) {
                    target = saved;
                    x = tag.getDouble("X");
                    y = tag.getDouble("Y");
                    z = tag.getDouble("Z");
                }
            }
        }
        player.getPersistentData().remove(ACTIVE_RED_SLOT_KEY);
        player.teleportTo(target, x, y, z, player.getYRot(), 0.0F);
        player.getPersistentData().putLong(GateService.COOLDOWN_KEY, target.getGameTime() + GateRules.PORTAL_COOLDOWN_TICKS);
    }

    /** Direct op teleport to a red world (optionally directly to one of its named districts). */
    public static @Nullable String debugTeleport(ServerPlayer player, String worldId) {
        return debugTeleport(player, worldId, null);
    }

    public static @Nullable String debugTeleport(ServerPlayer player, String worldId, @Nullable String districtId) {
        MinecraftServer server = player.getServer();
        if (server == null) return "Server unavailable.";
        ServerLevel redLevel = server.getLevel(RED_GATE);
        if (redLevel == null) return "Missing projectzero:red_gate dimension.";
        RedWorldDefinition def = RedWorldRegistry.byId(worldId);
        if (def == null) return "Unknown red world: " + worldId;

        RedGateSavedData data = RedGateSavedData.get(redLevel);
        RedGateSavedData.RedGateRecord rec = data.findByWorld(worldId);
        if (rec == null) {
            rec = data.allocate(def.id(), GateRank.C, GateSize.MEDIUM,
                    player.serverLevel().dimension().location(), player.blockPosition(), true);
        }
        ensureBuilt(redLevel, data, rec);

        BlockPos dest = rec.arrivalPos;
        if (districtId != null && !districtId.isBlank()) {
            var d = com.projectzero.gates.red.world.DrownedColonnadePlan.DistrictId.byId(districtId);
            if (d == null) {
                return "Unknown district '" + districtId + "'. Valid: lagoon_gate, colonnade_ward, aqueduct_terraces, hanging_gardens, temple_tree, archive_of_weights, high_court, sky_wards.";
            }
            var plan = com.projectzero.gates.red.world.DrownedColonnadePlan.getOrCreate(
                    rec.slot, rec.regionOrigin(), rec.worldRadius);
            dest = d.tpPos(rec.regionOrigin());
            // Build local 5x5 chunks immediately around the district landing spot so player never falls into unloaded air!
            if (rec.v2Chunked) {
                DrownedColonnadeBuilder.ensureChunksAround(redLevel, rec, plan,
                        com.projectzero.gates.red.world.RedWorldPalette.byId(def.palette()),
                        dest, RedGateRules.ENTRY_SYNC_CHUNK_RADIUS, 25);
                data.setDirty();
            }
        }

        if (!player.serverLevel().dimension().equals(RED_GATE)) {
            saveReturnPoint(player, player.serverLevel().dimension().location(), player.blockPosition());
        }
        player.getPersistentData().putInt(ACTIVE_RED_SLOT_KEY, rec.slot);
        player.teleportTo(redLevel, dest.getX() + 0.5, dest.getY() + 0.2, dest.getZ() + 0.5, 180.0F, 0.0F);
        return null;
    }

    /** Resets the red gate region the player is standing in (or all red gate records if outside). */
    public static String debugReset(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return "Server unavailable.";
        ServerLevel redLevel = server.getLevel(RED_GATE);
        if (redLevel == null) return "Missing projectzero:red_gate dimension.";
        RedGateSavedData data = RedGateSavedData.get(redLevel);

        if (player.serverLevel().dimension().equals(RED_GATE)) {
            RedGateSavedData.RedGateRecord rec = data.findContaining(player.blockPosition());
            if (rec != null) {
                FloorBossController ctrl = CONTROLLERS_BY_SLOT.remove(rec.slot);
                if (ctrl != null) {
                    CONTROLLERS_BY_BOSS.remove(ctrl.bossId());
                    ctrl.cleanupAll(redLevel);
                }
                rec.built = false;
                rec.bossDefeated = false;
                rec.highHallAnnounced = false;
                rec.storyRaidSpawned = false;
                rec.bossUuid = null;
                ensureBuilt(redLevel, data, rec);
                return "Rebuilt red gate slot " + rec.slot + " (" + rec.worldId + ").";
            }
        }
        clearRuntimeState();
        data.clearAll();
        return "Cleared all red gate region records.";
    }
}
