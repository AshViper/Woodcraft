package dev.woodcraft.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** A woodpile: up to MAX_PIECES firewood pieces lying on their side (8 per layer), each remembering its shape. */
public class FirewoodBlockEntity extends BlockEntity {
    public static final int MAX_PIECES = 32;
    private static final int[] ROW_ORDER = {1, 2, 0, 3};

    private String log = FirewoodData.DEFAULT.log();
    /** FirewoodData.code() of every piece, bottom first. */
    private final List<Integer> shapes = new ArrayList<>();
    /** 0: pieces lie along x, 1: along z. */
    private int axis;
    private boolean pickedUp;

    public FirewoodBlockEntity(BlockPos pos, BlockState state) {
        super(WoodcraftNeoForge.FIREWOOD_BLOCK_ENTITY.get(), pos, state);
        shapes.add(FirewoodData.DEFAULT.code());
    }

    public String getLog() { return log; }
    public int getCount() { return shapes.size(); }
    public int getShapeCode(int i) { return shapes.get(i); }
    public int getAxis() { return axis; }
    public boolean isPickedUp() { return pickedUp; }
    public void markPickedUp() { pickedUp = true; }

    public void setup(FirewoodData data, int axis) {
        this.log = data.log();
        this.axis = axis;
        shapes.clear();
        shapes.add(data.code());
        sync();
    }

    public boolean canAdd(String logId) { return shapes.size() < MAX_PIECES && log.equals(logId); }

    public void add(FirewoodData data) { shapes.add(data.code()); sync(); }

    /** Takes the top piece off the pile. @return its shape code */
    public int removeLast() {
        int code = shapes.remove(shapes.size() - 1);
        sync();
        return code;
    }

    public boolean isEmpty() { return shapes.isEmpty(); }

    /** Firewood handed back from the pile is the standard piece, so it stacks with everything else. */
    public ItemStack stackFor(int n) {
        ItemStack s = new ItemStack(WoodcraftNeoForge.FIREWOOD.get(), n);
        new FirewoodData(log, 4, 4).write(s);
        return s;
    }

    private void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    /** Centre of piece i in block pixels: {x, y, z, end} where end is 0/1 for the two pieces in a row. */
    public static int[] slot(int i, int axis) {
        int layer = i / 8, j = i % 8, col = j % 2, row = ROW_ORDER[(j / 2) % 4];
        int along = col * 8 + 4, across = row * 4 + 2, y = layer * 4 + 2;
        return axis == 0 ? new int[]{along, y, across, col} : new int[]{across, y, along, col};
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.putString("Log", log);
        tag.putInt("Axis", axis);
        tag.putIntArray("Shapes", shapes.stream().mapToInt(Integer::intValue).toArray());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        if (tag.contains("Log")) log = tag.getString("Log");
        axis = tag.getInt("Axis");
        shapes.clear();
        for (int c : tag.getIntArray("Shapes")) shapes.add(c);
        if (shapes.isEmpty()) shapes.add(FirewoodData.DEFAULT.code());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider reg) { return saveWithoutMetadata(reg); }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
