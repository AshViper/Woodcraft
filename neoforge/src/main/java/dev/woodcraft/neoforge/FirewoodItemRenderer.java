package dev.woodcraft.neoforge;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Draws a firewood item as the actual piece it was split from. */
public class FirewoodItemRenderer extends BlockEntityWithoutLevelRenderer {
    public FirewoodItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet models) {
        super(dispatcher, models);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf,
                             int light, int overlay) {
        FirewoodData d = FirewoodData.of(stack);
        BlockState log = ChoppingBlockEntity.stateOf(d.log());
        if (log == null) return;
        ps.pushPose();
        ps.translate(0, 0.25, 0); // centre the 8px tall piece in the unit cell
        ChoppingBlockRenderer.renderStandalone(ps, buf, log, d.piece(), light, overlay);
        ps.popPose();
    }
}
