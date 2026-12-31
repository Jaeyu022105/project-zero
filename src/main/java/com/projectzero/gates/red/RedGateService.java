package com.projectzero.gates.red;

import com.projectzero.ProjectZero;
import com.projectzero.gates.CorruptionService;
import com.projectzero.gates.GateBlock;
import com.projectzero.gates.GateBlockEntity;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateRules;
import com.projectzero.gates.GateService;
import com.projectzero.gates.GateSize;
import com.projectzero.gates.MobScaling;
import com.projectzero.gates.red.mob.LastMagistrateEntity;
import com.projectzero.gates.red.world.DrownedColonnadeBuilder;
import com.projectzero.guilds.GuildService;
import com.projectzero.instance.InstanceProtectionService;
import com.projectzero.instance.InstanceRules;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncRedGateClockPacket;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModItems;
import com.projectzero.story.Act3RedGateController;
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
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side orchestrator for Red Gate Worlds ({@code projectzero:red_gate}, DESIGN-DOCUMENT.md §9,
 * Red gate rules v2):
 * <ul>
 *   <li>Spawns looking identical to a normal gate of its rank ({@code GateBlock.RED = false}), with no approach warning.</li>
 *   <li>First entry starts a 10-second follow window ({@link RedGateRules#FOLLOW_WINDOW_TICKS}), then turns the overworld
 *       rift crimson ({@code RED = true}) and seals it so nobody else can enter.</li>
 *   <li>Blocks all external escape/help while trapped until the world's ruler dies, everyone dies, or the gate breaks.</li>
 *   <li>Ticks each gate's own inside day/night clock, applies data-driven survival hazards ({@code chill}),
 *       and breaks on raid loss or after {@code projectzero:redGateBreakDays} inside days with one monster surge + captain.</li>
 * </ul>
 */
public final class RedGateService {
    private RedGateService() {}

    public static final ResourceKey<Level> RED_GATE =
            ResourceKey.create(Registries.DIMENSION, ProjectZero.id("red_gate"));

    private static final String RETURN_KEY = ProjectZero.MOD_ID + ":red_gate_return";
    public static final String ACTIVE_RED_SLOT_KEY = ProjectZero.MOD_ID + ":active_red_slot";
    public static final String RED_BREAK_SLOT_KEY = ProjectZero.MOD_ID + ":red_break_slot";

    /** Active 3-bar FloorBossController instances keyed by Red Gate slot. */
    private static final Map<Integer, FloorBossController> CONTROLLERS_BY_SLOT = new ConcurrentHashMap<>();
    /** Fast boss UUID -> FloorBossController lookup for damage interception. */
    private static final Map<UUID, FloorBossController> CONTROLLERS_BY_BOSS = new ConcurrentHashMap<>();
    /** Short-lived bypass set while RedGateService itself is moving a player out (exit rift, break, debug). */
    private static final Set<UUID> AUTHORIZED_EXIT = ConcurrentHashMap.newKeySet();
    /** Short-lived chunk ticket (~30s, radius 2, never persisted) keeping an unloaded red rift's chunk loaded during a break. */
    private static final TicketType<ChunkPos> RED_BREAK_TICKET =
            TicketType.create("projectzero_red_break", Comparator.comparingLong(ChunkPos::toLong), 20 * 30);
    /** Deferred overworld gameTime at which a broken red gate spawns its surge (2 ticks after break). */
    private static final Map<Integer, Long> PENDING_BREAK_SURGE_TICK = new ConcurrentHashMap<>();

    public static void clearRuntimeState() {
        CONTROLLERS_BY_SLOT.clear();
        CONTROLLERS_BY_BOSS.clear();
        AUTHORIZED_EXIT.clear();
        PENDING_BREAK_SURGE_TICK.clear();
        RedTimeDilation.clearRuntimeState();
    }

    public static @Nullable FloorBossController controllerForBoss(UUID bossId) {
        return CONTROLLERS_BY_BOSS.get(bossId);
    }

    public static boolean isAuthorizedExit(UUID playerId) {
        return AUTHORIZED_EXIT.contains(playerId);
    }

    /**
     * True while {@code player} is inside an active (not yet cleared/broken/retired) Red Gate.
     * Used by waypoints, guilds, teleports, and non-op travel commands to enforce "no way out, no help in".
     */
    public static boolean isTrapped(ServerPlayer player) {
        if (player == null || player.level().isClientSide()) return false;
        if (!player.serverLevel().dimension().equals(RED_GATE)) return false;
        if (AUTHORIZED_EXIT.contains(player.getUUID())) return false;
        RedGateSavedData.RedGateRecord rec = RedGateSavedData.get(player.serverLevel()).findContaining(player.blockPosition());
        if (rec == null) return !player.hasPermissions(2) && !player.isCreative();
        return !rec.bossDefeated && !rec.broken && !rec.retired;
    }

    /**
     * Spawns a Red Gate rift in {@code originLevel} linked to a new region in {@code projectzero:red_gate}.
     * Per Red gate rules v2, the rift spawns with {@code GateBlock.RED = false} so it looks identical to
     * an ordinary gate of its rank until someone enters and the 10-second follow window seals it.
     */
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

        // Looks completely ordinary until the 10-second follow window seals it red!
        BlockState portalState = ModBlocks.GATE_PORTAL.get().defaultBlockState()
                .setValue(GateBlock.RANK, rank)
                .setValue(GateBlock.EXIT, false)
                .setValue(GateBlock.SEA, false)
                .setValue(GateBlock.BROKEN, false)
                .setValue(GateBlock.RED, false);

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
        originLevel.playSound(null, basePos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.8F, 0.9F);
        return rec;
    }

    /** Ticks an overworld anchor {@link GateBlockEntity} linked to a Red Gate slot. */
    public static void tickOverworldRedGate(ServerLevel originLevel, BlockPos anchorPos, BlockState state, GateBlockEntity anchorBe) {
        if (originLevel.getGameTime() % 10L != 0L) return;
        ServerLevel redLevel = originLevel.getServer().getLevel(RED_GATE);
        if (redLevel == null) return;
        RedGateSavedData data = RedGateSavedData.get(redLevel);
        RedGateSavedData.RedGateRecord rec = anchorBe.redSlot() >= 0 ? data.record(anchorBe.redSlot()) : null;
        if (rec == null) return;

        // The seal can fire while this chunk is unloaded; turn the rift red the next time it ticks.
        if (rec.sealed && !rec.retired && !rec.bossDefeated && !state.getValue(GateBlock.RED)) {
            paintRiftRed(originLevel, rec);
        }
        if (rec.broken && !rec.retired && (!state.getValue(GateBlock.BROKEN) || !state.getValue(GateBlock.RED))) {
            paintRiftBrokenAndRed(originLevel, rec);
        }

        // If a break surge is active outside, verify whether all surge monsters have been slain
        if (rec.broken && rec.breakSurgeSpawned && !rec.retired) {
            checkRedBreakSurgeCleared(originLevel, redLevel, data, rec, null);
        }
    }

    /** Enters a Red Gate portal (routed via {@code redSlot}/{@code redWorldId}, never {@code GateBlock.RED}). */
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

        if (rec.bossDefeated || rec.retired) {
            SystemNotices.system(player, NoticeType.WARNING,
                    Component.literal("This red gate has already collapsed.").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (rec.broken) {
            SystemNotices.system(player, NoticeType.WARNING,
                    Component.translatable("message.projectzero.red_gate.broken_entry").withStyle(ChatFormatting.RED));
            return;
        }
        if (rec.sealed || rec.deadHunters.contains(player.getUUID())) {
            // TODO(claude-text): sealed gate touch line
            SystemNotices.system(player, NoticeType.WARNING, Component.literal("RED GATE SEALED"),
                    Component.translatable("message.projectzero.red_gate.sealed").withStyle(ChatFormatting.RED), null);
            return;
        }

        // Story red gate ownership check: belongs to one player and their party (guildmates/same owner).
        if (!rec.storyId.isEmpty() && rec.ownerUuid != null && !rec.ownerUuid.equals(player.getUUID())) {
            var ownerGuild = GuildService.guildOf(server, rec.ownerUuid);
            var myGuild = GuildService.guildOf(player);
            boolean sameParty = ownerGuild != null && myGuild != null && ownerGuild.id().equals(myGuild.id());
            if (!sameParty && !player.hasPermissions(2)) {
                SystemNotices.system(player, NoticeType.WARNING,
                        Component.literal("This gate is bound to another hunter's raid.").withStyle(ChatFormatting.RED));
                return;
            }
        }

        ensureBuilt(redLevel, data, rec);

        // Start 10-second party follow window on the very first hunter entering
        long overworldTime = server.overworld().getGameTime();
        if (rec.followWindowEndsAt < 0L) {
            rec.followWindowEndsAt = overworldTime + RedGateRules.FOLLOW_WINDOW_TICKS;
        }
        rec.huntersInside.add(player.getUUID());
        rec.raidLostAtGameTime = -1L;
        data.setDirty();

        ServerLevel sourceLevel = player.serverLevel();
        saveReturnPoint(player, sourceLevel.dimension().location(), anchorPos.above());
        player.getPersistentData().putInt(ACTIVE_RED_SLOT_KEY, rec.slot);

        // Companions/pets already with the hunter enter alongside them
        BlockPos dest = rec.arrivalPos;
        bringNearbyCompanions(sourceLevel, redLevel, player, dest);

        player.teleportTo(redLevel, dest.getX() + 0.5, dest.getY() + 0.2, dest.getZ() + 0.5, 180.0F, 0.0F);
        player.getPersistentData().putLong(GateService.COOLDOWN_KEY, redLevel.getGameTime() + GateRules.PORTAL_COOLDOWN_TICKS);

        RedWorldDefinition def = RedWorldRegistry.byId(rec.worldId);
        syncClockToPlayer(player, rec, def);

        Component worldTitle = def != null ? Component.translatable(def.nameKey()) : Component.literal("THE DROWNED COLONNADE");
        player.connection.send(new ClientboundSetTitleTextPacket(worldTitle.copy().withStyle(ChatFormatting.RED, ChatFormatting.BOLD)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.translatable("message.projectzero.red_gate.arrival_subtitle").withStyle(ChatFormatting.GRAY)));

        if (Act3RedGateController.STORY_RED_GATE_ID.equals(rec.storyId)) {
            Act3RedGateController.onEnterStoryRedGate(player, redLevel, data, rec);
        }
        StoryService.onEnterRedGate(player, rec);
    }

    private static void bringNearbyCompanions(ServerLevel fromLevel, ServerLevel toLevel,
                                              ServerPlayer owner, BlockPos dest) {
        AABB near = owner.getBoundingBox().inflate(12.0);
        for (Mob mob : fromLevel.getEntitiesOfClass(Mob.class, near)) {
            if (mob instanceof OwnableEntity ownable && owner.getUUID().equals(ownable.getOwnerUUID())) {
                mob.changeDimension(new net.minecraft.world.level.portal.DimensionTransition(
                        toLevel,
                        new Vec3(dest.getX() + 0.5, dest.getY() + 0.2, dest.getZ() + 0.5),
                        Vec3.ZERO, mob.getYRot(), mob.getXRot(),
                        net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING));
            }
        }
    }

    public static void ensureBuilt(ServerLevel redLevel, RedGateSavedData data, RedGateSavedData.RedGateRecord rec) {
        if (rec.built) return;
        RedWorldDefinition def = RedWorldRegistry.byId(rec.worldId);
        if (def == null) def = RedWorldRegistry.pickRandom(redLevel.getRandom());
        DrownedColonnadeBuilder.buildAndPopulate(redLevel, rec, def);
        rec.built = true;
        data.setDirty();
    }

    /** Turns the overworld gate crimson ({@code RED = true}) and seals it so nobody else can enter. */
    public static void sealRedGate(MinecraftServer server, ServerLevel redLevel,
                                   RedGateSavedData data, RedGateSavedData.RedGateRecord rec) {
        if (rec.sealed) return;
        rec.sealed = true;
        rec.sealedAtGameTime = server.overworld().getGameTime();
        data.setDirty();

        ServerLevel originLevel = server.getLevel(ResourceKey.create(Registries.DIMENSION, rec.originDim));
        if (originLevel != null && originLevel.isLoaded(rec.gateAnchor)) {
            paintRiftRed(originLevel, rec);
            originLevel.playSound(null, rec.gateAnchor, SoundEvents.WITHER_SPAWN, SoundSource.BLOCKS, 0.9F, 0.55F);
        }

        // Notify every hunter currently inside
        for (ServerPlayer sp : playersInRegion(redLevel, rec)) {
            sp.level().playSound(null, sp.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(),
                    SoundSource.AMBIENT, 0.9F, 0.65F);
            // TODO(claude-text): clear condition System line on seal close
            SystemNotices.system(sp, NoticeType.WARNING, Component.literal("GATE SEALED"),
                    Component.translatable("message.projectzero.red_gate.clear_condition").withStyle(ChatFormatting.RED), null);
        }
    }

    /** Sets {@code GateBlock.RED} on every portal block of the overworld rift (the sealed look). */
    private static void paintRiftRed(ServerLevel originLevel, RedGateSavedData.RedGateRecord rec) {
        int pw = rec.size.portalWidth();
        int ph = rec.size.portalHeight();
        for (int w = 0; w < pw; w++) {
            for (int h = 0; h < ph; h++) {
                BlockPos p = rec.alongX ? rec.gateAnchor.offset(w, h, 0) : rec.gateAnchor.offset(0, h, w);
                BlockState oldSt = originLevel.getBlockState(p);
                if (oldSt.is(ModBlocks.GATE_PORTAL.get()) && !oldSt.getValue(GateBlock.RED)) {
                    BlockState redSt = oldSt.setValue(GateBlock.RED, true);
                    originLevel.setBlock(p, redSt, Block.UPDATE_ALL);
                    originLevel.sendBlockUpdated(p, oldSt, redSt, Block.UPDATE_ALL);
                }
            }
        }
    }

    /**
     * Global server-side tick for all active Red Gate records (runs even if nobody is inside {@code red_gate}
     * so follow-window seals and lost-raid break timers always finish cleanly).
     */
    public static void tickRedGateLifecycle(MinecraftServer server) {
        ServerLevel redLevel = server.getLevel(RED_GATE);
        if (redLevel == null) return;
        RedGateSavedData data = RedGateSavedData.get(redLevel);
        if (data.all().isEmpty()) return;

        long overworldTime = server.overworld().getGameTime();
        int breakDays = Math.max(1, server.overworld().getGameRules().getInt(RedGateRules.RULE_RED_GATE_BREAK_DAYS));

        List<RedGateSavedData.RedGateRecord> snapshot = new ArrayList<>(data.all());
        for (RedGateSavedData.RedGateRecord rec : snapshot) {
            if (rec.retired || rec.bossDefeated) continue;

            // 0. Finish any deferred break surge once the ticketed overworld rift chunk is loaded & ticking
            if (rec.broken && !rec.breakSurgeSpawned) {
                ServerLevel originLevel = server.getLevel(ResourceKey.create(Registries.DIMENSION, rec.originDim));
                if (originLevel != null) {
                    Long dueTick = PENDING_BREAK_SURGE_TICK.get(rec.slot);
                    if (dueTick == null) {
                        ChunkPos riftChunk = new ChunkPos(rec.gateAnchor);
                        originLevel.getChunkSource().addRegionTicket(RED_BREAK_TICKET, riftChunk, 2, riftChunk);
                        dueTick = originLevel.getGameTime() + 2L;
                        PENDING_BREAK_SURGE_TICK.put(rec.slot, dueTick);
                    }
                    if (originLevel.getGameTime() >= dueTick && originLevel.isLoaded(rec.gateAnchor)) {
                        PENDING_BREAK_SURGE_TICK.remove(rec.slot);
                        completeRedBreakSurge(originLevel, data, rec);
                    }
                }
                continue;
            }

            // 1. Follow window expires -> turn red and seal!
            if (!rec.sealed && rec.followWindowEndsAt >= 0L && overworldTime >= rec.followWindowEndsAt) {
                sealRedGate(server, redLevel, data, rec);
            }

            // 2. Lost raid break countdown (everyone inside died)
            if (!rec.broken && rec.raidLostAtGameTime >= 0L && overworldTime >= rec.raidLostAtGameTime) {
                triggerRedGateBreak(server, redLevel, data, rec, "raid_lost");
                continue;
            }

            // 3. Break by inside days elapsed (default 7 inside days; warn on days 5 and 6)
            if (rec.sealed && !rec.broken) {
                int completedDays = RedTimeDilation.completedInsideDays(rec.insideTicks);
                int dayNum = RedTimeDilation.insideDay(rec.insideTicks);
                int warn1 = Math.max(1, breakDays - 2);
                int warn2 = Math.max(2, breakDays - 1);
                if (dayNum >= warn1 && rec.warnedDay < warn1 && completedDays < breakDays) {
                    rec.warnedDay = warn1;
                    data.setDirty();
                    warnSealWeakening(redLevel, rec);
                } else if (dayNum >= warn2 && rec.warnedDay < warn2 && completedDays < breakDays) {
                    rec.warnedDay = warn2;
                    data.setDirty();
                    warnSealWeakening(redLevel, rec);
                }
                if (completedDays >= breakDays) {
                    triggerRedGateBreak(server, redLevel, data, rec, "time_expired");
                }
            }
        }
    }

    private static void warnSealWeakening(ServerLevel redLevel, RedGateSavedData.RedGateRecord rec) {
        // TODO(claude-text): day 5 / day 6 weakening warning
        for (ServerPlayer sp : playersInRegion(redLevel, rec)) {
            SystemNotices.system(sp, NoticeType.WARNING, Component.literal("SEAL WEAKENING"),
                    Component.translatable("message.projectzero.red_gate.seal_weakening").withStyle(ChatFormatting.RED), null);
            sp.level().playSound(null, sp.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 0.8F, 0.7F);
        }
    }

    /** Server tick inside {@code projectzero:red_gate}: inside clock, hazards, boss bars, streaming, and the forest edge. */
    public static void tickRedGateDimension(ServerLevel redLevel) {
        if (redLevel.players().isEmpty()) return;
        RedGateSavedData data = RedGateSavedData.get(redLevel);

        for (RedGateSavedData.RedGateRecord rec : new ArrayList<>(data.all())) {
            if (!rec.built || rec.retired) continue;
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
                    if (sp.isAlive() && !sp.isSpectator()) {
                        rec.huntersInside.add(sp.getUUID());
                    }
                    // The forest edge's barrier ring sits at the radius; this soft pushback only catches
                    // anyone who somehow ends up past it.
                    double dist = Math.hypot(dx, dz);
                    if (dist > radius + 0.5 && !sp.isSpectator() && !sp.getAbilities().instabuild) {
                        double nx = dx / dist, nz = dz / dist;
                        sp.setDeltaMovement(-nx * 0.45, 0.15, -nz * 0.45);
                        sp.hurtMarked = true;
                        if (redLevel.getGameTime() % 40L == 0L) {
                            sp.displayClientMessage(Component.literal("The forest will not let you through.")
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

            // Advance the red gate's own inside clock by 1 tick while any hunter is inside
            rec.insideTicks++;
            if (redLevel.getGameTime() % 20L == 0L) {
                data.setDirty();
                for (ServerPlayer sp : inRegion) {
                    syncClockToPlayer(sp, rec, def);
                }
            }

            // Apply data-driven environmental survival hazard (e.g. Drowned Colonnade night chill)
            if (def != null && !rec.bossDefeated) {
                tickWorldHazard(redLevel, rec, def, inRegion);
            }

            // Stream chunks & lazily spawn nearby district mobs, night patrols & boss in v2 worlds
            if (rec.v2Chunked) {
                DrownedColonnadeBuilder.tickStreamingAndSpawns(redLevel, data, rec, def, inRegion);
            }

            // High Hall first-entry System announcement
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

            // Manage FloorBossController for The Last Magistrate (3 health bars)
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

    /** Applies the red world's data-driven survival hazard using the gate's own inside clock (never level.isNight()). */
    private static void tickWorldHazard(ServerLevel redLevel, RedGateSavedData.RedGateRecord rec,
                                        RedWorldDefinition def, List<ServerPlayer> players) {
        RedWorldDefinition.HazardSpec hazard = def.hazard();
        if (hazard == null || hazard.strength() <= 0.0F || "none".equals(hazard.type())) return;

        boolean insideNight = RedTimeDilation.isInsideNight(rec.insideTicks);
        boolean active = switch (hazard.active()) {
            case "always" -> true;
            case "day" -> !insideNight;
            default -> insideNight; // "night"
        };
        if (!active) return;

        switch (hazard.type()) {
            case "chill" -> tickChillHazard(redLevel, rec, hazard.strength(), players);
            case "heat" -> {
                // TODO: implement desert heat hazard for future red worlds (§9)
            }
            case "frost" -> {
                // TODO: implement snowfield frost hazard for future red worlds (§9)
            }
            default -> {}
        }
    }

    private static void tickChillHazard(ServerLevel redLevel, RedGateSavedData.RedGateRecord rec,
                                        float strength, List<ServerPlayer> players) {
        int ceilY = rec.regionOrigin().getY() + InstanceRules.RED_WORLD_CEILING_OFFSET;
        for (ServerPlayer sp : players) {
            if (sp.isCreative() || sp.isSpectator() || !sp.isAlive()) continue;
            BlockPos pos = sp.blockPosition();
            if (hasOverheadShelter(redLevel, pos, ceilY)) continue;
            if (isNearWarmth(redLevel, pos, RedGateRules.CHILL_WARMTH_RADIUS)) continue;

            // Vanilla LivingEntity.aiStep() reduces ticksFrozen by 2/tick when not in powder snow.
            // Adding +3/tick outdoors gives net +1/tick (~7s to freeze); in water +4/tick gives net +2/tick (2x speed).
            int netGain = Math.max(1, Math.round(strength));
            if (sp.isInWater()) netGain *= 2;
            int added = 2 + netGain;
            int cap = sp.getTicksRequiredToFreeze() + 40;
            sp.setTicksFrozen(Math.min(cap, sp.getTicksFrozen() + added));
        }
    }

    /**
     * Checks whether solid shelter sits above the hunter, ignoring the invisible {@code BARRIER}
     * instance ceiling cap at {@code ceilY} (which would otherwise falsely block {@code canSeeSky}).
     */
    private static boolean hasOverheadShelter(ServerLevel level, BlockPos feetPos, int ceilY) {
        int maxScan = Math.min(feetPos.getY() + 28, ceilY - 1);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(feetPos.getX(), feetPos.getY() + 2, feetPos.getZ());
        for (int y = feetPos.getY() + 2; y <= maxScan; y++) {
            m.setY(y);
            BlockState st = level.getBlockState(m);
            if (st.isAir() || st.is(Blocks.BARRIER)) continue;
            if (st.blocksMotion()) return true;
        }
        return false;
    }

    private static boolean isNearWarmth(ServerLevel level, BlockPos center, int radius) {
        int r2 = radius * radius;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > r2) continue;
                for (int dy = -3; dy <= 3; dy++) {
                    m.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState st = level.getBlockState(m);
                    if (st.is(Blocks.FIRE) || st.is(Blocks.SOUL_FIRE) || st.is(Blocks.LAVA)
                            || st.getFluidState().is(Fluids.LAVA) || st.getFluidState().is(Fluids.FLOWING_LAVA)) {
                        return true;
                    }
                    if (st.getBlock() instanceof CampfireBlock && st.getValue(CampfireBlock.LIT)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Called from {@link RedGateEvents} when a hunter dies inside {@code projectzero:red_gate}. */
    public static void onHunterDiedInside(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        ServerLevel redLevel = player.serverLevel();
        if (!redLevel.dimension().equals(RED_GATE)) return;

        RedGateSavedData data = RedGateSavedData.get(redLevel);
        RedGateSavedData.RedGateRecord rec = data.findContaining(player.blockPosition());
        if (rec == null) return;

        rec.huntersInside.remove(player.getUUID());
        rec.deadHunters.add(player.getUUID());
        ModNetwork.sendToPlayer(player, SyncRedGateClockPacket.inactive());

        int remainingAlive = 0;
        for (ServerPlayer sp : playersInRegion(redLevel, rec)) {
            if (!sp.getUUID().equals(player.getUUID()) && sp.isAlive() && !sp.isSpectator()) {
                remainingAlive++;
            }
        }

        if (remainingAlive == 0 && !rec.bossDefeated && !rec.broken && !rec.retired) {
            rec.raidLostAtGameTime = server.overworld().getGameTime() + RedGateRules.LOST_RAID_BREAK_DELAY_TICKS;
            SystemNotices.system(player, NoticeType.WARNING, Component.literal("RAID LOST"),
                    Component.translatable("message.projectzero.red_gate.raid_lost").withStyle(ChatFormatting.RED), null);
        }
        data.setDirty();
    }

    /**
     * Triggers a Red Gate Break (raid lost, time expired, or {@code /pz redgate break}):
     * expels anyone still inside, spawns one surge of Aurelline monsters + 1 elite captain outside
     * (never The Last Magistrate), spreads corruption, and wipes/retires the inside region.
     */
    public static boolean triggerRedGateBreak(MinecraftServer server, ServerLevel redLevel,
                                              RedGateSavedData data, RedGateSavedData.RedGateRecord rec, String reason) {
        if (rec.broken || rec.bossDefeated || rec.retired) return false;
        rec.broken = true;
        rec.breakSurgeSpawned = false;
        rec.raidLostAtGameTime = -1L;

        // 1. Put a short-lived region ticket (radius 2, ~30s, not persisted) on the overworld rift's chunk
        //    BEFORE throwing survivors out, so the rift turns BROKEN+RED reliably even when far from spawn.
        ServerLevel originLevel = server.getLevel(ResourceKey.create(Registries.DIMENSION, rec.originDim));
        if (originLevel != null) {
            ChunkPos riftChunk = new ChunkPos(rec.gateAnchor);
            originLevel.getChunkSource().addRegionTicket(RED_BREAK_TICKET, riftChunk, 2, riftChunk);
            originLevel.getChunk(riftChunk.x, riftChunk.z);
            paintRiftBrokenAndRed(originLevel, rec);
        }

        // 2. Throw everyone still inside out to the overworld gate
        for (ServerPlayer sp : playersInRegion(redLevel, rec)) {
            SystemNotices.system(sp, NoticeType.WARNING, Component.literal("RED GATE BREAK"),
                    Component.translatable("message.projectzero.red_gate.break_expelled").withStyle(ChatFormatting.RED), null);
            returnFromRedGate(sp, rec);
        }

        // 3. Wipe/retire inside entities & bounds cleanly
        FloorBossController ctrl = CONTROLLERS_BY_SLOT.remove(rec.slot);
        if (ctrl != null) {
            CONTROLLERS_BY_BOSS.remove(ctrl.bossId());
            ctrl.cleanupAll(redLevel);
        }
        BlockPos origin = rec.regionOrigin();
        int wipeR = Math.max(600, rec.worldRadius + 40);
        AABB regionBox = new AABB(
                origin.getX() - wipeR, 0, origin.getZ() - wipeR,
                origin.getX() + wipeR, 256, origin.getZ() + wipeR);
        for (Mob mob : redLevel.getEntitiesOfClass(Mob.class, regionBox)) {
            mob.discard();
        }
        rec.builtChunks.clear();
        rec.huntersInside.clear();
        rec.bossUuid = null;
        data.setDirty();

        // 4. Spawn the surge + captain + corruption 2 ticks later once the ticketed chunk is ticking
        if (originLevel != null) {
            PENDING_BREAK_SURGE_TICK.put(rec.slot, originLevel.getGameTime() + 2L);
        }

        ProjectZero.LOGGER.info("Red Gate slot {} ({}) broke (reason={})", rec.slot, rec.worldId, reason);
        return true;
    }

    private static void paintRiftBrokenAndRed(ServerLevel originLevel, RedGateSavedData.RedGateRecord rec) {
        int pw = rec.size.portalWidth();
        int ph = rec.size.portalHeight();
        for (int w = 0; w < pw; w++) {
            for (int h = 0; h < ph; h++) {
                BlockPos p = rec.alongX ? rec.gateAnchor.offset(w, h, 0) : rec.gateAnchor.offset(0, h, w);
                BlockState oldSt = originLevel.getBlockState(p);
                if (oldSt.is(ModBlocks.GATE_PORTAL.get())) {
                    BlockState brk = oldSt.setValue(GateBlock.RED, true).setValue(GateBlock.BROKEN, true);
                    originLevel.setBlock(p, brk, Block.UPDATE_ALL);
                    originLevel.sendBlockUpdated(p, oldSt, brk, Block.UPDATE_ALL);
                }
            }
        }
    }

    private static void completeRedBreakSurge(ServerLevel originLevel, RedGateSavedData data,
                                              RedGateSavedData.RedGateRecord rec) {
        if (rec.breakSurgeSpawned || rec.retired) return;
        rec.breakSurgeSpawned = true;
        data.setDirty();

        paintRiftBrokenAndRed(originLevel, rec);
        spawnRedBreakSurge(originLevel, rec);
        CorruptionService.onBreakWave(originLevel, rec.gateAnchor, -(rec.slot + 1000), rec.rank, false, 1);

        Component title = Component.literal("RED GATE BREAK").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        Component sub = Component.literal("A surge of monsters pours out of the " + rec.rank.name() + "-Rank Red Gate!")
                .withStyle(ChatFormatting.GOLD);
        Vec3 c = Vec3.atCenterOf(rec.gateAnchor);
        double r2 = GateRules.AGING_MESSAGE_RADIUS * GateRules.AGING_MESSAGE_RADIUS;
        for (ServerPlayer sp : originLevel.players()) {
            if (!sp.isSpectator() && sp.position().distanceToSqr(c) <= r2) {
                sp.connection.send(new ClientboundSetTitleTextPacket(title));
                sp.connection.send(new ClientboundSetSubtitleTextPacket(sub));
                SystemNotices.system(sp, NoticeType.WARNING, Component.literal("RED GATE BREAK"), sub, null);
            }
        }
        originLevel.playSound(null, rec.gateAnchor, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.3F, 0.72F);
    }

    private static void spawnRedBreakSurge(ServerLevel originLevel, RedGateSavedData.RedGateRecord rec) {
        RandomSource rng = originLevel.getRandom();
        BlockPos anchor = rec.gateAnchor;
        GateRank rank = DrownedColonnadeBuilder.combatRankFor(rec);
        int mobLv = rank.minLevel() + Math.max(1, (rank.maxLevel() - rank.minLevel()) / 2);

        ServerPlayer nearestTarget = originLevel.players().stream()
                .filter(p -> !p.isSpectator() && p.isAlive()
                        && p.blockPosition().closerThan(anchor, GateRules.AGING_MESSAGE_RADIUS))
                .min(Comparator.comparingDouble(p -> p.distanceToSqr(Vec3.atCenterOf(anchor))))
                .orElse(null);

        int count = RedGateRules.breakSurgeCount(rec.rank);
        for (int i = 0; i < count; i++) {
            Mob mob = switch (i % 3) {
                case 0 -> ModEntities.BRINE_LANCER.get().create(originLevel);
                case 1 -> ModEntities.HOLLOW_CHORISTER.get().create(originLevel);
                default -> ModEntities.GULL_WRAITH.get().create(originLevel);
            };
            if (mob == null) continue;
            Vec3 spot = surgeSpawnSpot(originLevel, anchor, rng);
            double y = (i % 3 == 2) ? spot.y + 4.0 : spot.y;
            mob.moveTo(spot.x, y, spot.z, rng.nextFloat() * 360F, 0F);
            mob.setPersistenceRequired();
            mob.finalizeSpawn(originLevel, originLevel.getCurrentDifficultyAt(BlockPos.containing(spot)), MobSpawnType.EVENT, null);
            MobScaling.apply(mob, rank, mobLv);
            mob.getPersistentData().putInt(RED_BREAK_SLOT_KEY, rec.slot);
            mob.getPersistentData().putInt(GateService.BREAK_WAVE_KEY, 1);
            if (nearestTarget != null) mob.setTarget(nearestTarget);
            originLevel.addFreshEntity(mob);
        }

        // One elite captain (NEVER The Last Magistrate!)
        Mob captain = ModEntities.BRINE_LANCER.get().create(originLevel);
        if (captain != null) {
            Vec3 spot = surgeSpawnSpot(originLevel, anchor, rng);
            captain.moveTo(spot.x, spot.y, spot.z, rng.nextFloat() * 360F, 0F);
            captain.setPersistenceRequired();
            captain.finalizeSpawn(originLevel, originLevel.getCurrentDifficultyAt(BlockPos.containing(spot)), MobSpawnType.EVENT, null);
            MobScaling.apply(captain, rank, Math.min(rank.maxLevel(), mobLv + 5));
            AttributeInstance hp = captain.getAttribute(Attributes.MAX_HEALTH);
            if (hp != null) {
                hp.setBaseValue(hp.getBaseValue() * 2.0);
                captain.setHealth(captain.getMaxHealth());
            }
            captain.setCustomName(Component.translatable("entity.projectzero.red_surge_captain")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            captain.setCustomNameVisible(true);
            captain.getPersistentData().putInt(RED_BREAK_SLOT_KEY, rec.slot);
            captain.getPersistentData().putInt(GateService.BREAK_WAVE_KEY, 1);
            if (nearestTarget != null) captain.setTarget(nearestTarget);
            originLevel.addFreshEntity(captain);
        }
    }

    private static Vec3 surgeSpawnSpot(ServerLevel level, BlockPos anchorPos, RandomSource random) {
        double angle = random.nextDouble() * Math.PI * 2;
        double dist = 2.0 + random.nextDouble() * 4.5;
        int x = (int) Math.round(anchorPos.getX() + 0.5 + Math.cos(angle) * dist);
        int z = (int) Math.round(anchorPos.getZ() + 0.5 + Math.sin(angle) * dist);
        int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (Math.abs(topY - anchorPos.getY()) > 10) topY = anchorPos.getY();
        return new Vec3(x + 0.5, topY, z + 0.5);
    }

    /** Called when any mob tagged {@link #RED_BREAK_SLOT_KEY} dies in the overworld. */
    public static void onRedBreakMobKilled(ServerLevel level, LivingEntity killed) {
        if (!killed.getPersistentData().contains(RED_BREAK_SLOT_KEY)) return;
        int slot = killed.getPersistentData().getInt(RED_BREAK_SLOT_KEY);
        ServerLevel redLevel = level.getServer().getLevel(RED_GATE);
        if (redLevel == null) return;
        RedGateSavedData data = RedGateSavedData.get(redLevel);
        RedGateSavedData.RedGateRecord rec = data.record(slot);
        if (rec == null || !rec.broken || rec.retired) return;
        checkRedBreakSurgeCleared(level, redLevel, data, rec, killed);
    }

    private static void checkRedBreakSurgeCleared(ServerLevel originLevel, ServerLevel redLevel,
                                                  RedGateSavedData data, RedGateSavedData.RedGateRecord rec,
                                                  @Nullable LivingEntity ignoreDying) {
        Vec3 center = Vec3.atCenterOf(rec.gateAnchor);
        AABB scan = new AABB(center, center).inflate(GateRules.BREAK_WAVE_SCAN_RADIUS);
        boolean anyAlive = !originLevel.getEntitiesOfClass(Mob.class, scan, m ->
                m != ignoreDying && m.isAlive()
                        && m.getPersistentData().contains(RED_BREAK_SLOT_KEY)
                        && m.getPersistentData().getInt(RED_BREAK_SLOT_KEY) == rec.slot
        ).isEmpty();
        if (anyAlive) return;

        rec.retired = true;
        closeOverworldRedGate(originLevel.getServer(), rec);
        CorruptionService.startRecede(originLevel, rec.gateAnchor);
        data.remove(rec.slot);

        double r2 = GateRules.AGING_MESSAGE_RADIUS * GateRules.AGING_MESSAGE_RADIUS;
        for (ServerPlayer sp : originLevel.players()) {
            if (!sp.isSpectator() && sp.position().distanceToSqr(center) <= r2) {
                SystemNotices.system(sp, NoticeType.GATE, Component.literal("SURGE CONTAINED"),
                        Component.translatable("message.projectzero.red_gate.break_contained").withStyle(ChatFormatting.GOLD), null);
                sp.level().playSound(null, sp.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                        SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        }
    }

    public static void onBossDefeated(ServerLevel redLevel, RedGateSavedData data,
                                      RedGateSavedData.RedGateRecord rec, List<ServerPlayer> inRegion) {
        if (rec.bossDefeated) return;
        rec.bossDefeated = true;
        data.setDirty();

        // Open exit rifts beside the boss throne AND at the arrival point
        placeExitRift(redLevel, rec.bossHallPos.offset(0, 1, -3), rec.rank);
        placeExitRift(redLevel, rec.arrivalPos.offset(0, 0, 2), rec.rank);

        // Close the overworld red gate entrance
        closeOverworldRedGate(redLevel.getServer(), rec);

        // Drop boss Awakening Shards at the High Hall center
        ItemEntity shards = new ItemEntity(redLevel, rec.bossHallPos.getX() + 0.5, rec.bossHallPos.getY() + 1.0,
                rec.bossHallPos.getZ() + 0.5, new ItemStack(ModItems.AWAKENING_SHARD.get(), 2));
        shards.setDefaultPickUpDelay();
        redLevel.addFreshEntity(shards);

        int ratio = RedTimeDilation.ratio(redLevel.getServer());
        String timeSummary = "Time inside: " + RedTimeDilation.formatInsideElapsed(rec.insideTicks)
                + " · Outside: " + RedTimeDilation.formatOutsideElapsed(rec.insideTicks, ratio);

        for (ServerPlayer sp : inRegion) {
            MilestoneTracker.recordGateCleared(sp);
            GuildService.onGateCleared(sp, rec.rank);
            com.projectzero.continent.ContinentProgress.onGateCleared(sp, rec.originDim, rec.rank);
            if (Act3RedGateController.STORY_RED_GATE_ID.equals(rec.storyId)) {
                SystemNotices.system(sp, NoticeType.QUEST, Component.literal("EXIT CONDITION MET"),
                        Component.translatable("story.projectzero.act3.magistrate.kill_1").withStyle(ChatFormatting.GOLD), null);
                SystemNotices.system(sp, NoticeType.QUEST,
                        Component.translatable("story.projectzero.act3.magistrate.kill_2").withStyle(ChatFormatting.AQUA));
            } else {
                SystemNotices.system(sp, NoticeType.GATE, Component.literal("RED GATE CLEARED"),
                        Component.literal("The Last Magistrate has fallen. Exit rifts have opened. " + timeSummary)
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
        RedGateSavedData.RedGateRecord rec = null;
        if (server != null) {
            ServerLevel redLevel = server.getLevel(RED_GATE);
            if (redLevel != null) {
                int slot = player.getPersistentData().contains(ACTIVE_RED_SLOT_KEY)
                        ? player.getPersistentData().getInt(ACTIVE_RED_SLOT_KEY) : -1;
                RedGateSavedData data = RedGateSavedData.get(redLevel);
                rec = slot >= 0 ? data.record(slot) : data.findContaining(player.blockPosition());
            }
        }
        returnFromRedGate(player, rec);
    }

    public static void returnFromRedGate(ServerPlayer player, @Nullable RedGateSavedData.RedGateRecord rec) {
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
        ServerLevel sourceLevel = player.serverLevel();
        if (rec != null) {
            rec.huntersInside.remove(player.getUUID());
            ServerLevel redLevel = server.getLevel(RED_GATE);
            if (redLevel != null) RedGateSavedData.get(redLevel).setDirty();
        }

        player.getPersistentData().remove(ACTIVE_RED_SLOT_KEY);
        ModNetwork.sendToPlayer(player, SyncRedGateClockPacket.inactive());

        AUTHORIZED_EXIT.add(player.getUUID());
        try {
            if (sourceLevel.dimension().equals(RED_GATE)) {
                bringNearbyCompanions(sourceLevel, target, player, BlockPos.containing(x, y, z));
            }
            player.teleportTo(target, x, y, z, player.getYRot(), 0.0F);
        } finally {
            AUTHORIZED_EXIT.remove(player.getUUID());
        }
        player.getPersistentData().putLong(GateService.COOLDOWN_KEY, target.getGameTime() + GateRules.PORTAL_COOLDOWN_TICKS);

        // On leaving a red gate, report both elapsed inside and outside time totals
        if (rec != null && rec.insideTicks > 0L) {
            int ratio = RedTimeDilation.ratio(server);
            SystemNotices.system(player, NoticeType.GATE, Component.literal("RED GATE EXITED"),
                    Component.literal("Elapsed inside: " + RedTimeDilation.formatInsideElapsed(rec.insideTicks)
                            + " · Outside: " + RedTimeDilation.formatOutsideElapsed(rec.insideTicks, ratio))
                            .withStyle(ChatFormatting.AQUA), null);
        }
    }

    public static void syncClockToPlayer(ServerPlayer player, RedGateSavedData.RedGateRecord rec, @Nullable RedWorldDefinition def) {
        int ratio = RedTimeDilation.ratio(player.getServer());
        String nameKey = def != null ? def.nameKey() : "red_world.projectzero.drowned_colonnade.name";
        String hazardType = (def != null && def.hazard() != null) ? def.hazard().type() : "none";
        ModNetwork.sendToPlayer(player, new SyncRedGateClockPacket(true, rec.insideTicks, ratio, nameKey, hazardType));
    }

    public static List<ServerPlayer> playersInRegion(ServerLevel redLevel, RedGateSavedData.RedGateRecord rec) {
        List<ServerPlayer> out = new ArrayList<>();
        BlockPos origin = rec.regionOrigin();
        int regionWindow = Math.max(600, rec.worldRadius + 100);
        for (ServerPlayer sp : redLevel.players()) {
            if (Math.abs(sp.getX() - origin.getX()) <= regionWindow && Math.abs(sp.getZ() - origin.getZ()) <= regionWindow) {
                out.add(sp);
            }
        }
        return out;
    }

    /** Finds the red gate record the player is currently inside, or the one they are looking at in the overworld. */
    public static @Nullable RedGateSavedData.RedGateRecord findPlayerOrLookedAtRecord(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return null;
        ServerLevel redLevel = server.getLevel(RED_GATE);
        if (redLevel == null) return null;
        RedGateSavedData data = RedGateSavedData.get(redLevel);

        if (player.serverLevel().dimension().equals(RED_GATE)) {
            RedGateSavedData.RedGateRecord rec = data.findContaining(player.blockPosition());
            if (rec != null) return rec;
        }
        GateBlockEntity looked = com.projectzero.gates.GateCommands.findLookedAtAnchor(player, player.serverLevel());
        if (looked != null && looked.redSlot() >= 0) {
            return data.record(looked.redSlot());
        }
        // Fallback: latest non-retired record
        RedGateSavedData.RedGateRecord latest = null;
        for (RedGateSavedData.RedGateRecord r : data.all()) {
            if (!r.retired) latest = r;
        }
        return latest;
    }

    /** Debug: jump the inside clock forward by {@code days} inside days. */
    public static String debugAdvanceClock(ServerPlayer player, double days) {
        MinecraftServer server = player.getServer();
        if (server == null) return "Server unavailable.";
        ServerLevel redLevel = server.getLevel(RED_GATE);
        if (redLevel == null) return "Missing projectzero:red_gate dimension.";
        RedGateSavedData data = RedGateSavedData.get(redLevel);
        RedGateSavedData.RedGateRecord rec = findPlayerOrLookedAtRecord(player);
        if (rec == null) return "No active red gate found (stand inside one or look at one).";

        long delta = Math.round(days * RedGateRules.DAY_TICKS);
        rec.insideTicks = Math.max(0L, rec.insideTicks + delta);
        data.setDirty();

        RedWorldDefinition def = RedWorldRegistry.byId(rec.worldId);
        for (ServerPlayer sp : playersInRegion(redLevel, rec)) {
            syncClockToPlayer(sp, rec, def);
        }
        boolean night = RedTimeDilation.isInsideNight(rec.insideTicks);
        return "Red gate slot " + rec.slot + " clock -> "
                + RedTimeDilation.formatInsideClock(rec.insideTicks)
                + (night ? " [NIGHT]" : " [DAY]")
                + " (Outside: " + RedTimeDilation.formatOutsideElapsed(rec.insideTicks, RedTimeDilation.ratio(server)) + ").";
    }

    /** Debug: force-seal a red gate immediately. */
    public static String debugForceSeal(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return "Server unavailable.";
        ServerLevel redLevel = server.getLevel(RED_GATE);
        if (redLevel == null) return "Missing projectzero:red_gate dimension.";
        RedGateSavedData data = RedGateSavedData.get(redLevel);
        RedGateSavedData.RedGateRecord rec = findPlayerOrLookedAtRecord(player);
        if (rec == null) return "No active red gate found.";
        if (rec.sealed) return "Red gate slot " + rec.slot + " is already sealed.";
        sealRedGate(server, redLevel, data, rec);
        return "Forced seal on red gate slot " + rec.slot + " (" + rec.worldId + ").";
    }

    /** Debug: force a red gate break immediately. */
    public static String debugForceBreak(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return "Server unavailable.";
        ServerLevel redLevel = server.getLevel(RED_GATE);
        if (redLevel == null) return "Missing projectzero:red_gate dimension.";
        RedGateSavedData data = RedGateSavedData.get(redLevel);
        RedGateSavedData.RedGateRecord rec = findPlayerOrLookedAtRecord(player);
        if (rec == null) return "No active red gate found.";
        if (!triggerRedGateBreak(server, redLevel, data, rec, "debug_command")) {
            return "Red gate slot " + rec.slot + " is already broken, cleared, or retired.";
        }
        return "Triggered Red Gate Break on slot " + rec.slot + " at " + rec.gateAnchor.toShortString() + ".";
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
            rec = data.allocate(def.id(), GateRank.B, GateSize.MEDIUM,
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
        syncClockToPlayer(player, rec, def);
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
                rec.sealed = false;
                rec.broken = false;
                rec.breakSurgeSpawned = false;
                rec.retired = false;
                rec.followWindowEndsAt = -1L;
                rec.sealedAtGameTime = -1L;
                rec.raidLostAtGameTime = -1L;
                rec.insideTicks = 0L;
                rec.warnedDay = 0;
                rec.deadHunters.clear();
                rec.bossUuid = null;
                ensureBuilt(redLevel, data, rec);
                syncClockToPlayer(player, rec, RedWorldRegistry.byId(rec.worldId));
                return "Rebuilt red gate slot " + rec.slot + " (" + rec.worldId + ").";
            }
        }
        clearRuntimeState();
        data.clearAll();
        return "Cleared all red gate region records.";
    }
}
