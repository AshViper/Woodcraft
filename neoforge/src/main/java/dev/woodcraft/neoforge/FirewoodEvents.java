package dev.woodcraft.neoforge;

import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

@EventBusSubscriber(modid = WoodcraftNeoForge.MODID)
public class FirewoodEvents {
    /** Picking firewood up turns it into the standard piece so that every piece of a species stacks. */
    @SubscribeEvent
    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        ItemStack stack = event.getItemEntity().getItem();
        if (stack.getItem() instanceof FirewoodItem) FirewoodData.of(stack).normalized().write(stack);
    }
}
