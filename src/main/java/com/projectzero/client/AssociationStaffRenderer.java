package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.association.npc.AssociationStaffEntity;
import com.projectzero.association.npc.StaffRole;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders Association staff NPCs using vanilla {@link PlayerModel} so Claude can repaint the
 * 64x64 skins without code changes.
 * Skins are drawn by tools/textures/association_npcs.py. The receptionist uses the slim-arm model.
 */
public class AssociationStaffRenderer extends HumanoidMobRenderer<AssociationStaffEntity, PlayerModel<AssociationStaffEntity>> {
    private static final ResourceLocation RECEPTIONIST = ProjectZero.id("textures/entity/association/receptionist.png");
    private static final ResourceLocation QUEST_CLERK = ProjectZero.id("textures/entity/association/quest_clerk.png");
    private static final ResourceLocation APPRAISER = ProjectZero.id("textures/entity/association/appraiser.png");
    private static final ResourceLocation[] LOUNGE = {
            ProjectZero.id("textures/entity/association/lounge_hunter_0.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_1.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_2.png")
    };

    private final PlayerModel<AssociationStaffEntity> wide;
    private final PlayerModel<AssociationStaffEntity> slim;

    public AssociationStaffRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.wide = this.model;
        this.slim = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    @Override
    public void render(AssociationStaffEntity entity, float yaw, float partialTicks,
                       com.mojang.blaze3d.vertex.PoseStack pose,
                       net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        this.model = entity.role() == StaffRole.RECEPTIONIST ? slim : wide;
        super.render(entity, yaw, partialTicks, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(AssociationStaffEntity entity) {
        StaffRole role = entity.role();
        return switch (role) {
            case RECEPTIONIST -> RECEPTIONIST;
            case QUEST_CLERK -> QUEST_CLERK;
            case APPRAISER -> APPRAISER;
            case LOUNGE_HUNTER -> LOUNGE[Math.floorMod(entity.variant(), LOUNGE.length)];
        };
    }
}
