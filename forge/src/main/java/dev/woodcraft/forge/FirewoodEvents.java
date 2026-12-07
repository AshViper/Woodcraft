package dev.woodcraft.forge;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WoodcraftForge.MODID)
public class FirewoodEvents {
    /** Picking firewood up turns it into the standard piece so that every piece of a species stacks. */
    @SubscribeEvent
    public static void onPickup(EntityItemPickupEvent event) {
        ItemStack stack = event.getItem().getItem();
        if (stack.getItem() instanceof FirewoodItem) FirewoodData.of(stack).normalized().write(stack);
    }
}
