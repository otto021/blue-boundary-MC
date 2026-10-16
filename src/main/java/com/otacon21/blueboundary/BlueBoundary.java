package com.otacon21.blueboundary;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(BlueBoundary.MODID)
public class BlueBoundary {
    public static final String MODID = "blue_boundary";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);

    public static final DeferredItem<Item> PENCIL = ITEMS.register("pencil",
            () -> new PencilItem(new Item.Properties().stacksTo(1)));

    /** Un farol que no da luz. */
    public static final DeferredBlock<LampBlock> LAMP = BLOCKS.register("lamp",
            () -> new LampBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN).lightLevel(state -> 0)));
    public static final DeferredItem<BlockItem> LAMP_ITEM = ITEMS.registerSimpleBlockItem("lamp", LAMP);

    public BlueBoundary(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(BlueBoundary::addToCreativeTab);
        modBus.addListener(BlueBoundary::registerPayloads);
        modBus.addListener(ModConfigEvent.Loading.class, Config::onConfigChanged);
        modBus.addListener(ModConfigEvent.Reloading.class, Config::onConfigChanged);
    }

    /** El lápiz y la lámpara van al final de la pestaña vanilla de herramientas, sin pestaña propia. */
    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(PENCIL.get());
            event.accept(LAMP_ITEM.get());
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(SyncPayload.TYPE, SyncPayload.CODEC, (payload, ctx) -> ClientLines.apply(payload))
                .playToClient(ViewPayload.TYPE, ViewPayload.CODEC, (payload, ctx) -> ClientLines.viewAll = payload.enabled());
    }
}
