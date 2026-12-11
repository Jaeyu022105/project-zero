package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.association.npc.AssociationStaffEntity;
import com.projectzero.association.npc.StaffRole;
import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Jointed humanoid renderer for Hunter's Association staff NPCs.
 * Keeps existing 64x64 skins drawn by tools/textures/association_npcs.py; Receptionist uses slim arms.
 */
public class AssociationStaffRenderer extends NpcHumanoidRenderer<AssociationStaffEntity> {
    private static final ResourceLocation RECEPTIONIST = ProjectZero.id("textures/entity/association/receptionist.png");
    private static final ResourceLocation QUEST_CLERK = ProjectZero.id("textures/entity/association/quest_clerk.png");
    private static final ResourceLocation APPRAISER = ProjectZero.id("textures/entity/association/appraiser.png");
    private static final ResourceLocation[] LOUNGE = {
            ProjectZero.id("textures/entity/association/lounge_hunter_0.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_1.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_2.png")
    };

    public AssociationStaffRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, false);
    }

    @Override
    protected boolean isSlim(AssociationStaffEntity entity) {
        return entity.role() == StaffRole.RECEPTIONIST;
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
