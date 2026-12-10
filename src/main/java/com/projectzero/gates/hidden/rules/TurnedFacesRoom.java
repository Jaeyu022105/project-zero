package com.projectzero.gates.hidden.rules;

import com.projectzero.gates.hidden.HiddenDungeonSavedData;
import com.projectzero.gates.hidden.StoneStatueEntity;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Rule Room 1: **Hall of Turned Faces** (`turned_faces`, DESIGN-DOCUMENT.md §9).
 * Stone statues stand in recessed alcoves along both walls. While any living player looks at a
 * statue with line of sight, it freezes completely; when unwatched, it rushes forward and strikes hard.
 */
public final class TurnedFacesRoom implements HiddenRuleRoom {
    public static final String ID = "turned_faces";

    @Override
    public String id() { return ID; }

    @Override
    public String crypticLineKey() { return "hidden.projectzero.room.turned_faces.cryptic"; }

    @Override
    public int length() { return 26; }

    /** TODO(claude-art): restyle Hall of Turned Faces alcoves, stone pedestals, and carved faces. */
    @Override
    public void buildInterior(ServerLevel level, BlockPos entryFloor, int halfWidth, int height, boolean kneelingCourt) {
        int cx = entryFloor.getX();
        int fy = entryFloor.getY();
        int z0 = entryFloor.getZ();
        BlockState pillar = kneelingCourt ? Blocks.POLISHED_DIORITE.defaultBlockState() : Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        BlockState slab = kneelingCourt ? Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState() : Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState();

        // Pedestal alcoves along left and right walls where the statues stand.
        int[] zSpots = {6, 13, 20};
        for (int dz : zSpots) {
            for (int side : new int[]{-1, 1}) {
                int px = cx + side * (halfWidth - 1);
                level.setBlock(new BlockPos(px, fy, z0 + dz), pillar, 2);
                level.setBlock(new BlockPos(px, fy + 1, z0 + dz - 1), slab, 2);
                level.setBlock(new BlockPos(px, fy + 1, z0 + dz + 1), slab, 2);
                // Dim soul lantern overhead so silhouettes are readable without bright glare.
                level.setBlock(new BlockPos(cx + side * (halfWidth - 2), fy + height - 2, z0 + dz),
                        Blocks.SOUL_LANTERN.defaultBlockState(), 2);
            }
        }
    }

    @Override
    public void onInitialize(ServerLevel level, HiddenDungeonSavedData.HiddenSection section,
                             HiddenDungeonSavedData.RoomInstance room) {
        int cx = room.entryFloor.getX();
        int fy = room.entryFloor.getY();
        int z0 = room.entryFloor.getZ();
        int[] zSpots = {7, 14, 21};
        for (int i = 0; i < zSpots.length; i++) {
            for (int side : new int[]{-1, 1}) {
                // Spawn 4 statues in normal hidden dungeons, 5 in Kneeling Court.
                if (i == 2 && side == 1 && !section.kneelingCourt) continue;
                StoneStatueEntity statue = ModEntities.STONE_STATUE.get().create(level);
                if (statue == null) continue;
                double sx = cx + side * 4.5 + 0.5;
                double sz = z0 + zSpots[i] + 0.5;
                float yaw = side < 0 ? -90.0F : 90.0F;
                statue.moveTo(sx, fy + 1.0, sz, yaw, 0.0F);
                statue.yBodyRot = yaw;
                statue.yHeadRot = yaw;
                statue.setHiddenSlot(section.slot);
                level.addFreshEntity(statue);
            }
        }
    }

    @Override
    public void tick(ServerLevel level, HiddenDungeonSavedData.HiddenSection section,
                     HiddenDungeonSavedData.RoomInstance room, List<ServerPlayer> playersInside) {
        // If Tamsin Reed is panicking across the Hall of Turned Faces (Act II), statues lock onto her unless watched!
        com.projectzero.story.npc.StoryHunterEntity panickingTamsin = null;
        if (section.kneelingCourt) {
            List<com.projectzero.story.npc.StoryHunterEntity> hunters = level.getEntitiesOfClass(
                    com.projectzero.story.npc.StoryHunterEntity.class, room.bounds().inflate(1.5),
                    com.projectzero.story.npc.StoryHunterEntity::isPanickingTamsin);
            if (!hunters.isEmpty()) {
                panickingTamsin = hunters.get(0);
            }
        }
        List<StoneStatueEntity> statues = level.getEntitiesOfClass(StoneStatueEntity.class, room.bounds().inflate(1.5));
        for (StoneStatueEntity statue : statues) {
            statue.tickTurnedFaceRule(level, playersInside, panickingTamsin);
        }
    }
}
