package dev.woodcraft.neoforge;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * A firewood stack = log species + the shape of the split piece (cross-section w x d in pixels, 2..4, w <= d).
 * That is only 6 shapes, so pieces of the same species and shape stack.
 */
public record FirewoodData(String log, int w, int d) {
    public static final FirewoodData DEFAULT = new FirewoodData("minecraft:oak_log", 4, 4);

    public FirewoodData {
        int a = Mth.clamp(Math.min(w, d), 2, 4), b = Mth.clamp(Math.max(w, d), 2, 4);
        w = a;
        d = b;
    }

    public static FirewoodData of(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return DEFAULT;
        CompoundTag t = cd.copyTag();
        if (!t.contains("Log")) return DEFAULT;
        return new FirewoodData(t.getString("Log"), t.contains("W") ? t.getInt("W") : 4, t.contains("D") ? t.getInt("D") : 4);
    }

    public void write(ItemStack stack) {
        CompoundTag t = new CompoundTag();
        t.putString("Log", log);
        if (w != 4 || d != 4) {
            t.putInt("W", w);
            t.putInt("D", d);
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
    }

    /** Shapes a placed piece can take, weighted towards the common 4x4 / 3x4 pieces. */
    private static final int[] SHAPE_POOL = {44, 44, 44, 34, 34, 34, 24, 24, 33, 33, 23, 22};

    /** The standard piece: what firewood becomes when picked up, so that all of a species stacks. */
    public FirewoodData normalized() { return new FirewoodData(log, 4, 4); }

    public boolean isStandard() { return w == 4 && d == 4; }

    /** A shape for a newly placed piece: keeps a real shape if the stack still has one, otherwise a natural mix. */
    public FirewoodData forPlacing(RandomSource random) {
        return isStandard() ? fromCode(log, SHAPE_POOL[random.nextInt(SHAPE_POOL.length)]) : this;
    }

    public int code() { return w * 10 + d; }

    public static FirewoodData fromCode(String log, int code) { return new FirewoodData(log, code / 10, code % 10); }

    /** The piece to draw: a standing w x d piece with the +x / +z faces cut. */
    public ChoppingBlockEntity.Piece piece() {
        ChoppingBlockEntity.Piece p = new ChoppingBlockEntity.Piece(0, 0, w, d);
        p.cuts = 2 | 8;
        return p;
    }
}
