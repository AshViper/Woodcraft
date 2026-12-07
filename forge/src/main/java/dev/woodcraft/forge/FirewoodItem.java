package dev.woodcraft.forge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

public class FirewoodItem extends Item {
    public FirewoodItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getBurnTime(ItemStack stack, RecipeType<?> recipeType) {
        return 200;
    }

    /** Sneak + right-click places the piece on the ground, keeping its shape. */
    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null || !player.isSecondaryUseActive()) return InteractionResult.PASS;
        Level level = ctx.getLevel();
        FirewoodData data = FirewoodData.of(ctx.getItemInHand());
        String logId = data.log();
        FirewoodData placed = data.forPlacing(level.random);

        BlockPos clicked = ctx.getClickedPos();
        if (level.getBlockEntity(clicked) instanceof FirewoodBlockEntity pile) {
            if (!pile.canAdd(logId)) return InteractionResult.FAIL;
            if (!level.isClientSide) {
                pile.add(placed);
                level.playSound(null, clicked, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8f, 1.2f);
                if (!player.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        BlockPlaceContext bpc = new BlockPlaceContext(ctx);
        BlockPos pos = bpc.getClickedPos();
        BlockState state = WoodcraftForge.FIREWOOD_BLOCK.get().defaultBlockState();
        if (!bpc.canPlace() || !state.canSurvive(level, pos)) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            level.setBlock(pos, state, Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof FirewoodBlockEntity be) {
                // logs run left-right in front of the player
                be.setup(placed, player.getDirection().getAxis() == Direction.Axis.Z ? 0 : 1);
            }
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8f, 1.2f);
            if (!player.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    Minecraft mc = Minecraft.getInstance();
                    renderer = new FirewoodItemRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
                }
                return renderer;
            }
        });
    }
}
