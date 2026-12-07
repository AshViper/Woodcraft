package dev.woodcraft.neoforge;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** Draws every piece of the woodpile lying on its side, ring faces pointing out of the ends. */
public class FirewoodBlockRenderer implements BlockEntityRenderer<FirewoodBlockEntity> {
    public FirewoodBlockRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(FirewoodBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        BlockState log = ChoppingBlockEntity.stateOf(be.getLog());
        if (log == null) return;
        for (int i = 0; i < be.getCount(); i++) {
            FirewoodData data = FirewoodData.fromCode(be.getLog(), be.getShapeCode(i));
            int[] s = FirewoodBlockEntity.slot(i, be.getAxis());
            float y = (i / 8) * 4 + data.w() / 2f; // the thinner side is vertical, resting on the layer below
            ps.pushPose();
            ps.translate(s[0] / 16.0, y / 16.0, s[2] / 16.0);
            if (be.getAxis() == 0) {
                ps.mulPose(Axis.ZP.rotationDegrees(s[3] == 0 ? 90 : -90));
            } else {
                ps.mulPose(Axis.XP.rotationDegrees(s[3] == 0 ? -90 : 90));
                ps.mulPose(Axis.YP.rotationDegrees(90)); // put the wide side across the pile
            }
            ps.translate(-0.5, -0.25, -0.5); // standing piece: centre at (0.5, 0.25, 0.5)
            ChoppingBlockRenderer.renderStandalone(ps, buf, log, data.piece(), light, overlay, true);
            ps.popPose();
        }
    }
}
