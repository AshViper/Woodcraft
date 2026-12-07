package dev.woodcraft.neoforge;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(WoodcraftNeoForge.MODID)
public class WoodcraftNeoForge {
    public static final String MODID = "woodcraft";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    public static final DeferredBlock<Block> CHOPPING_BLOCK = BLOCKS.registerBlock("chopping_block",
            ChoppingBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f)
                    .sound(SoundType.WOOD).noOcclusion());
    public static final DeferredItem<net.minecraft.world.item.BlockItem> CHOPPING_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("chopping_block", CHOPPING_BLOCK);
    public static final DeferredItem<Item> FIREWOOD = ITEMS.registerItem("firewood", FirewoodItem::new, new Item.Properties());

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, MODID);
    public static final java.util.function.Supplier<BlockEntityType<ChoppingBlockEntity>> CHOPPING_BLOCK_ENTITY = BLOCK_ENTITIES.register("chopping_block",
            () -> BlockEntityType.Builder.of(ChoppingBlockEntity::new, CHOPPING_BLOCK.get()).build(null));

    public static final DeferredBlock<Block> FIREWOOD_BLOCK = BLOCKS.registerBlock("firewood_piece",
            FirewoodBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.5f)
                    .sound(SoundType.WOOD).noOcclusion().noLootTable());
    public static final java.util.function.Supplier<BlockEntityType<FirewoodBlockEntity>> FIREWOOD_BLOCK_ENTITY = BLOCK_ENTITIES.register("firewood_piece",
            () -> BlockEntityType.Builder.of(FirewoodBlockEntity::new, FIREWOOD_BLOCK.get()).build(null));

    public WoodcraftNeoForge(IEventBus bus) {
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
