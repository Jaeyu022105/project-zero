package com.projectzero.gates.red.world;

import com.projectzero.gates.red.RedGateSavedData;
import com.projectzero.gates.red.RedWorld;
import com.projectzero.gates.red.RedWorldDefinition;
import com.projectzero.gates.red.RedWorldRegistry;
import com.projectzero.registry.ModEntities;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/** The Drowned Colonnade as a {@link RedWorld}; the work is done by {@link DrownedColonnadeBuilder}. */
public final class ColonnadeWorld implements RedWorld {
    @Override public String id() { return RedWorldRegistry.DROWNED_COLONNADE; }

    @Override
    public void start(ServerLevel level, RedGateSavedData.RedGateRecord rec, RedWorldDefinition def) {
        DrownedColonnadeBuilder.buildAndPopulate(level, rec, def);
    }

    @Override
    public void tick(ServerLevel level, RedGateSavedData data, RedGateSavedData.RedGateRecord rec, RedWorldDefinition def, List<ServerPlayer> players) {
        DrownedColonnadeBuilder.tickStreamingAndSpawns(level, data, rec, def, players);
    }

    @Override
    public int ensureAround(ServerLevel level, RedGateSavedData.RedGateRecord rec, RedWorldDefinition def, BlockPos focus, int chunkRadius, int max) {
        return DrownedColonnadeBuilder.ensureChunksAround(level, rec,
                DrownedColonnadePlan.getOrCreate(rec.slot, rec.regionOrigin(), rec.worldRadius),
                RedWorldPalette.byId(def != null ? def.palette() : "aurelline_marble"), focus, chunkRadius, max);
    }

    @Override
    public List<String> districts() {
        return Arrays.stream(DrownedColonnadePlan.DistrictId.values()).map(DrownedColonnadePlan.DistrictId::id).toList();
    }

    @Override
    public @Nullable BlockPos districtPos(RedGateSavedData.RedGateRecord rec, String district) {
        var d = DrownedColonnadePlan.DistrictId.byId(district);
        return d == null ? null : d.tpPos(rec.regionOrigin());
    }

    @Override
    public List<EntityType<? extends Mob>> surgeMobs() {
        return List.of(ModEntities.BRINE_LANCER.get(), ModEntities.HOLLOW_CHORISTER.get(), ModEntities.GULL_WRAITH.get());
    }

    @Override
    public void onNearBoss(RedGateSavedData.RedGateRecord rec, List<ServerPlayer> near) {
        for (ServerPlayer sp : near) {
            SystemNotices.system(sp, NoticeType.GATE, Component.literal("HIGH HALL"),
                    Component.translatable("story.projectzero.act3.magistrate.enter_1").withStyle(ChatFormatting.RED), null);
            SystemNotices.system(sp, NoticeType.GATE,
                    Component.translatable("story.projectzero.act3.magistrate.enter_2").withStyle(ChatFormatting.WHITE));
        }
    }
}
