package com.projectzero.client.transit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.city.transit.EscalatorBlock;
import com.projectzero.city.transit.EscalatorBlockEntity;
import com.projectzero.city.transit.EscalatorRide;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The moving steps. Each block draws the pieces of step that are inside it right now, cut off at its edges, and the
 * next block draws the rest, so a whole flight reads as one chain. Steps grow out of the comb at the foot and sink
 * level with the floor at the head.
 */
public class EscalatorRenderer implements BlockEntityRenderer<EscalatorBlockEntity> {
    private static final ResourceLocation STEP = ProjectZero.id("block/escalator_step");
    /** Depth and height of one step, in blocks. */
    private static final float DEPTH = 0.5F;
    private static final float PANEL = 1 / 16F;

    public EscalatorRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(EscalatorBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState s = be.getBlockState();
        if (be.getLevel() == null || !(s.getBlock() instanceof EscalatorBlock)) return;
        Direction climb = s.getValue(EscalatorBlock.FACING);
        boolean head = !isSlope(be, be.getLevel().getBlockState(be.getBlockPos().relative(climb).above()), climb);
        boolean foot = !isSlope(be, be.getLevel().getBlockState(be.getBlockPos().relative(climb.getOpposite()).below()), climb);
        double ticks = be.getLevel().getGameTime() % 160_000 + partial;
        float shift = (float) (ticks * EscalatorRide.SPEED % DEPTH);
        if (!s.getValue(EscalatorBlock.UP)) shift = DEPTH - shift;

        boolean left = s.getValue(EscalatorBlock.LEFT), right = s.getValue(EscalatorBlock.RIGHT);
        float x0 = left ? PANEL : 0, x1 = right ? 1 - PANEL : 1;
        TextureAtlasSprite art = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(STEP);
        VertexConsumer out = buffers.getBuffer(Sheets.solidBlockSheet());
        pose.pushPose();
        TransitClient.face(pose, climb);
        PoseStack.Pose p = pose.last();
        // The drawing holds four steps: yellow edge on the left or not (across), on the right or not (down).
        float u = left ? 0 : 0.5F, v = right ? 0 : 0.5F;
        for (int i = -1; i <= 1; i++) {
            float at = shift + i * DEPTH;                    // where the step's front edge is along the slope
            float a = Math.max(at, 0), b = Math.min(at + DEPTH, 1);
            if (b - a < 1.0E-3F) continue;
            float top = head ? Math.min(at + DEPTH, 1) : at + DEPTH;
            float va = v + (at + DEPTH - a) / DEPTH * 0.25F, vb = v + (at + DEPTH - b) / DEPTH * 0.25F;
            quad(out, p, art, light, 0, 1, 0, x0, top, 1 - a, x1, top, 1 - a, x1, top, 1 - b, x0, top, 1 - b, u, u + 0.5F, va, vb);
            float base = Math.max(at, 0);
            if ((at >= 0 || foot) && top - base > 1.0E-3F) {
                float vt = v + 0.25F, vf = vt + (top - base) / DEPTH * 0.25F;
                quad(out, p, art, light, 0, 0, 1, x0, base, 1 - a, x1, base, 1 - a, x1, top, 1 - a, x0, top, 1 - a, u, u + 0.5F, vf, vt);
            }
        }
        pose.popPose();
    }

    private static boolean isSlope(EscalatorBlockEntity be, BlockState s, Direction climb) {
        return s.is(be.getBlockState().getBlock()) && s.getValue(EscalatorBlock.FACING) == climb;
    }

    private static void quad(VertexConsumer out, PoseStack.Pose p, TextureAtlasSprite art, int light, float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                             float dx, float dy, float dz, float u0, float u1, float v0, float v1) {
        vertex(out, p, art, light, nx, ny, nz, ax, ay, az, u0, v0);
        vertex(out, p, art, light, nx, ny, nz, bx, by, bz, u1, v0);
        vertex(out, p, art, light, nx, ny, nz, cx, cy, cz, u1, v1);
        vertex(out, p, art, light, nx, ny, nz, dx, dy, dz, u0, v1);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose p, TextureAtlasSprite art, int light, float nx, float ny, float nz,
                               float x, float y, float z, float u, float v) {
        out.addVertex(p, x, y, z).setColor(255, 255, 255, 255).setUv(art.getU(Mth.clamp(u, 0, 1)), art.getV(Mth.clamp(v, 0, 1)))
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
    }
}
