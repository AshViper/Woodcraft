package dev.woodcraft.neoforge;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ChoppingBlock extends Block implements EntityBlock {
    public static final MapCodec<ChoppingBlock> CODEC = simpleCodec(ChoppingBlock::new);
    public static final BooleanProperty HAS_LOG = BooleanProperty.create("has_log");
    private static final VoxelShape BASE = Block.box(1, 0, 1, 15, 10, 15);
    private static final VoxelShape WITH_LOG = Shapes.or(BASE, Block.box(4, 10, 4, 12, 18, 12));

    public ChoppingBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HAS_LOG, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HAS_LOG);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(HAS_LOG) ? shapeFor(level, pos) : BASE;
    }

    /** Outline / collision follow the remaining pieces (each inset a hair so the seams show). */
    private static VoxelShape shapeFor(BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ChoppingBlockEntity be && !be.getPieces().isEmpty()) {
            VoxelShape s = BASE;
            for (ChoppingBlockEntity.Piece p : be.getPieces()) {
                s = Shapes.or(s, Block.box(4 + p.x0 + 0.2, 10, 4 + p.z0 + 0.2, 4 + p.x1 - 0.2, 18, 4 + p.z1 - 0.2));
            }
            return s;
        }
        return WITH_LOG;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChoppingBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != WoodcraftNeoForge.CHOPPING_BLOCK_ENTITY.get()) return null;
        return (l, p, s, be) -> ((ChoppingBlockEntity) be).serverTick();
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ChoppingBlockEntity be) {
            be.dropContents(level);
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ChoppingBlockEntity be)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        boolean hasLog = state.getValue(HAS_LOG);

        if (!hasLog && held.is(ItemTags.LOGS)) {
            if (!level.isClientSide) {
                be.placeLog(held.getItem());
                level.setBlock(pos, state.setValue(HAS_LOG, true), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f);
                if (!player.getAbilities().instabuild) held.shrink(1);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (hasLog && held.getItem() instanceof AxeItem) {
            if (!level.isClientSide && be.chop((ServerLevel) level, hit.getLocation(), player.getDirection()) == 2) {
                held.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
