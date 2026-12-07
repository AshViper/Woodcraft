package dev.woodcraft.forge;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(WoodcraftForge.MODID)
public class WoodcraftForge {
    public static final String MODID = "woodcraft";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    public static final RegistryObject<Block> CHOPPING_BLOCK = BLOCKS.register("chopping_block",
            () -> new ChoppingBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(2.0f).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Item> CHOPPING_BLOCK_ITEM = ITEMS.register("chopping_block",
            () -> new net.minecraft.world.item.BlockItem(CHOPPING_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<Item> FIREWOOD = ITEMS.register("firewood",
            () -> new FirewoodItem(new Item.Properties()));

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);
    public static final RegistryObject<BlockEntityType<ChoppingBlockEntity>> CHOPPING_BLOCK_ENTITY = BLOCK_ENTITIES.register("chopping_block",
            () -> BlockEntityType.Builder.of(ChoppingBlockEntity::new, CHOPPING_BLOCK.get()).build(null));

    public static final RegistryObject<Block> FIREWOOD_BLOCK = BLOCKS.register("firewood_piece",
            () -> new FirewoodBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(0.5f).sound(SoundType.WOOD).noOcclusion().noLootTable()));
    public static final RegistryObject<BlockEntityType<FirewoodBlockEntity>> FIREWOOD_BLOCK_ENTITY = BLOCK_ENTITIES.register("firewood_piece",
            () -> BlockEntityType.Builder.of(FirewoodBlockEntity::new, FIREWOOD_BLOCK.get()).build(null));

    public WoodcraftForge() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        bus.addListener(this::addCreative);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(CHOPPING_BLOCK_ITEM);
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(FIREWOOD);
    }
}
