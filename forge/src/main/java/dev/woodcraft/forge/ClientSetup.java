package dev.woodcraft.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WoodcraftForge.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(WoodcraftForge.CHOPPING_BLOCK_ENTITY.get(), ChoppingBlockRenderer::new);
        event.registerBlockEntityRenderer(WoodcraftForge.FIREWOOD_BLOCK_ENTITY.get(), FirewoodBlockRenderer::new);
    }
}
