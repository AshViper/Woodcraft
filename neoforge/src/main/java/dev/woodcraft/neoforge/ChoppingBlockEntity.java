package dev.woodcraft.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The log standing on the block is an 8x8 px footprint split into rectangular pieces.
 * Each axe strike cuts the piece under the cursor in two (cut position = where you clicked).
 * Pieces that are small enough (<= DONE_SIZE both ways) pop out as firewood.
 */
public class ChoppingBlockEntity extends BlockEntity {
    public static final int HIT_COOLDOWN = 5;
    public static final int LOG_PX = 8;
    public static final int DONE_SIZE = 4;
    public static final int MIN_PIECE = 2;
    public static final int POP_DELAY = 9;

    public static final class Piece {
        public int x0, z0, x1, z1;
        /** 0: separated along x, 1: along z. */
        public int axis;
        /** -1 / +1 which side of the cut this piece is on, 0 = never split. */
        public int side;
        public int born = -100000;
        /** Bitmask of cut faces: 1=-x, 2=+x, 4=-z, 8=+z. */
        public int cuts;

        public Piece(int x0, int z0, int x1, int z1) { this.x0 = x0; this.z0 = z0; this.x1 = x1; this.z1 = z1; }
        public int w() { return x1 - x0; }
        public int d() { return z1 - z0; }
        public boolean done() { return w() <= DONE_SIZE && d() <= DONE_SIZE; }
    }

    private String logId = "";
    private final List<Piece> pieces = new ArrayList<>();
    private long lastHitTime = -1000;

    public ChoppingBlockEntity(BlockPos pos, BlockState state) {
        super(WoodcraftNeoForge.CHOPPING_BLOCK_ENTITY.get(), pos, state);
    }

    public boolean hasLog() { return !logId.isEmpty(); }
    public BlockState getLogState() { return stateOf(logId); }
    public List<Piece> getPieces() { return pieces; }
    public long getLastHitTime() { return lastHitTime; }

    public static BlockState stateOf(String id) {
        if (id.isEmpty()) return null;
        Block b = Block.byItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        return b == Blocks.AIR ? null : b.defaultBlockState();
    }

    private void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    public void placeLog(Item item) {
        logId = BuiltInRegistries.ITEM.getKey(item).toString();
        pieces.clear();
        pieces.add(new Piece(0, 0, LOG_PX, LOG_PX));
        lastHitTime = -1000;
        sync();
    }

    /** @return 0 rejected, 1 strike accepted, 2 strike accepted and every piece is now firewood-sized. */
    public int chop(ServerLevel level, Vec3 hit, Direction facing) {
        long now = level.getGameTime();
        if (!hasLog() || now - lastHitTime < HIT_COOLDOWN) return 0;

        double lx = (hit.x - worldPosition.getX()) * 16.0 - 4.0;
        double lz = (hit.z - worldPosition.getZ()) * 16.0 - 4.0;
        Piece target = null;
        double best = Double.MAX_VALUE;
        for (Piece p : pieces) {
            if (p.done()) continue;
            double dx = Math.max(Math.max(p.x0 - lx, 0), lx - p.x1);
            double dz = Math.max(Math.max(p.z0 - lz, 0), lz - p.z1);
            double dist = dx * dx + dz * dz;
            if (dist < best) { best = dist; target = p; }
        }
        if (target == null) return 0;

        boolean cutX = target.w() != target.d() ? target.w() > target.d() : facing.getAxis() == Direction.Axis.Z;
        int c = (int) Math.round(cutX ? lx : lz);
        c = Mth.clamp(c, (cutX ? target.x0 : target.z0) + MIN_PIECE, (cutX ? target.x1 : target.z1) - MIN_PIECE);

        Piece a = new Piece(target.x0, target.z0, target.x1, target.z1);
        Piece b = new Piece(target.x0, target.z0, target.x1, target.z1);
        if (cutX) { a.x1 = c; b.x0 = c; } else { a.z1 = c; b.z0 = c; }
        a.cuts = b.cuts = target.cuts;
        if (cutX) { a.cuts |= 2; b.cuts |= 1; } else { a.cuts |= 8; b.cuts |= 4; }
        a.axis = b.axis = cutX ? 0 : 1;
        a.side = -1; b.side = 1;
        a.born = b.born = (int) now;
        pieces.remove(target);
        pieces.add(a);
        pieces.add(b);
        lastHitTime = now;

        BlockState logState = getLogState();
        var sound = logState.getSoundType();
        level.playSound(null, worldPosition, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0f, 0.75f + level.random.nextFloat() * 0.3f);
        level.playSound(null, worldPosition, sound.getBreakSound(), SoundSource.BLOCKS, 0.9f, 0.7f);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, logState), hit.x, hit.y, hit.z,
                18, 0.15, 0.1, 0.15, 0.1);

        boolean allDone = true;
        for (Piece p : pieces) allDone &= p.done();
        sync();
        return allDone ? 2 : 1;
    }

    public void serverTick() {
        if (pieces.isEmpty() || !(level instanceof ServerLevel sl)) return;
        boolean changed = false;
        Iterator<Piece> it = pieces.iterator();
        while (it.hasNext()) {
            Piece p = it.next();
            if (p.done() && (int) sl.getGameTime() - p.born >= POP_DELAY) {
                popFirewood(sl, p);
                it.remove();
                changed = true;
            }
        }
        if (changed) {
            if (pieces.isEmpty()) {
                logId = "";
                sl.setBlock(worldPosition, getBlockState().setValue(ChoppingBlock.HAS_LOG, false), Block.UPDATE_ALL);
            }
            sync();
        }
    }

    private void popFirewood(ServerLevel sl, Piece p) {
        double x = worldPosition.getX() + (4 + (p.x0 + p.x1) / 2.0) / 16.0;
        double z = worldPosition.getZ() + (4 + (p.z0 + p.z1) / 2.0) / 16.0;
        ItemStack stack = new ItemStack(WoodcraftNeoForge.FIREWOOD.get());
        new FirewoodData(logId, p.w(), p.d()).write(stack);
        ItemEntity e = new ItemEntity(sl, x, worldPosition.getY() + 0.8, z, stack);
        e.setDeltaMovement((x - worldPosition.getX() - 0.5) * 0.6 + (sl.random.nextDouble() - 0.5) * 0.08, 0.22,
                (z - worldPosition.getZ() - 0.5) * 0.6 + (sl.random.nextDouble() - 0.5) * 0.08);
        sl.addFreshEntity(e);
        sl.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4f, 0.7f + sl.random.nextFloat() * 0.3f);
    }

    /** Called when the block is removed so nothing is lost. */
    public void dropContents(Level level) {
        if (level.isClientSide || !hasLog()) return;
        if (pieces.size() == 1 && pieces.get(0).w() == LOG_PX && pieces.get(0).d() == LOG_PX) {
            Block.popResource(level, worldPosition, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(logId))));
        } else if (!pieces.isEmpty()) {
            for (Piece p : pieces) {
                ItemStack stack = new ItemStack(WoodcraftNeoForge.FIREWOOD.get());
                new FirewoodData(logId, p.w(), p.d()).write(stack);
                Block.popResource(level, worldPosition, stack);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.putString("Log", logId);
        tag.putLong("LastHit", lastHitTime);
        int[] flat = new int[pieces.size() * 8];
        for (int i = 0; i < pieces.size(); i++) {
            Piece p = pieces.get(i);
            int[] v = {p.x0, p.z0, p.x1, p.z1, p.axis, p.side, p.born, p.cuts};
            System.arraycopy(v, 0, flat, i * 8, 8);
        }
        tag.putIntArray("Pieces", flat);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        logId = tag.getString("Log");
        lastHitTime = tag.getLong("LastHit");
        pieces.clear();
        int[] flat = tag.getIntArray("Pieces");
        for (int i = 0; i + 7 < flat.length; i += 8) {
            Piece p = new Piece(flat[i], flat[i + 1], flat[i + 2], flat[i + 3]);
            p.axis = flat[i + 4]; p.side = flat[i + 5]; p.born = flat[i + 6]; p.cuts = flat[i + 7];
            pieces.add(p);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider reg) { return saveWithoutMetadata(reg); }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
