package dev.woodcraft.forge;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Zooms in while aiming an axe at a loaded chopping block, with a punch + shake on every strike. */
@Mod.EventBusSubscriber(modid = WoodcraftForge.MODID, value = Dist.CLIENT)
public class ChopCamera {
    private static final float ZOOM = 0.72f;
    private static float prevZoom = 1f, zoom = 1f;
    private static BlockPos target = null;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        prevZoom = zoom;
        target = null;
        float goal = 1f;
        if (mc.player != null && mc.level != null && mc.screen == null
                && mc.hitResult instanceof BlockHitResult bh && bh.getType() == HitResult.Type.BLOCK
                && mc.player.getMainHandItem().getItem() instanceof AxeItem) {
            BlockState s = mc.level.getBlockState(bh.getBlockPos());
            if (s.getBlock() instanceof ChoppingBlock && s.getValue(ChoppingBlock.HAS_LOG)) {
                goal = ZOOM;
                target = bh.getBlockPos();
            }
        }
        zoom += (goal - zoom) * 0.22f;
    }

    private static float strikeAge(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (target == null || mc.level == null) return 99f;
        if (mc.level.getBlockEntity(target) instanceof ChoppingBlockEntity be) {
            return mc.level.getGameTime() + partial - be.getLastHitTime();
        }
        return 99f;
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov e) {
        float pt = (float) e.getPartialTick();
        float t = strikeAge(pt);
        float punch = t >= 0 && t < 10 ? (float) Math.exp(-t * 0.5) * 0.06f : 0f;
        e.setFOV(e.getFOV() * Mth.lerp(pt, prevZoom, zoom) * (1.0 - punch));
    }

    @SubscribeEvent
    public static void onAngles(ViewportEvent.ComputeCameraAngles e) {
        float t = strikeAge((float) e.getPartialTick());
        if (t >= 0 && t < 14) {
            e.setRoll(e.getRoll() + (float) (Math.sin(t * 2.3) * Math.exp(-t * 0.35) * 1.4));
        }
    }
}
