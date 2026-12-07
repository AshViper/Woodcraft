package dev.woodcraft.neoforge;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A single split piece of firewood standing on the ground. Right-click picks it up. */
public class FirewoodBlock extends Block implements EntityBlock {
    public static final MapCodec<FirewoodBlock> CODEC = simpleCodec(FirewoodBlock::new);

    public FirewoodBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() { return CODEC; }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (level.getBlockEntity(pos) instanceof FirewoodBlockEntity be) {
            int x0 = 99, y0 = 99, z0 = 99, x1 = 0, y1 = 0, z1 = 0;
            for (int i = 0; i < be.getCount(); i++) {
                int[] c = FirewoodBlockEntity.slot(i, be.getAxis());
                int hx = be.getAxis() == 0 ? 4 : 2, hz = be.getAxis() == 0 ? 2 : 4;
                x0 = Math.min(x0, c[0] - hx); x1 = Math.max(x1, c[0] + hx);
                y0 = Math.min(y0, c[1] - 2);  y1 = Math.max(y1, c[1] + 2);
                z0 = Math.min(z0, c[2] - hz); z1 = Math.max(z1, c[2] + hz);
            }
            return Block.box(x0, y0, z0, x1, y1, z1);
        }
        return Block.box(4, 0, 4, 12, 4, 12);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        if (dir == Direction.DOWN && !state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FirewoodBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof FirewoodBlockEntity be) {
            if (!level.isClientSide) {
                be.removeLast();
                ItemStack stack = be.stackFor(1);
                if (be.isEmpty()) {
                    be.markPickedUp();
                    level.removeBlock(pos, false);
                }
                if (!player.getInventory().add(stack)) player.drop(stack, false);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5f, 1.0f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof FirewoodBlockEntity be && !be.isPickedUp()) {
            Block.popResource(level, pos, be.stackFor(be.getCount()));
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
