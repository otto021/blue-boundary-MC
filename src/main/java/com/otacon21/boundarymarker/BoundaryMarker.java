package com.otacon21.boundarymarker;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(BoundaryMarker.MODID)
public class BoundaryMarker {
    public static final String MODID = "boundary_marker";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredItem<Item> PENCIL = ITEMS.register("pencil",
            () -> new PencilItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("principal",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.boundary_marker"))
                    .icon(() -> new ItemStack(PENCIL.get()))
                    .displayItems((params, out) -> {
                        out.accept(PENCIL.get());
                    })
                    .build());

    public BoundaryMarker(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        ITEMS.register(modBus);
        TABS.register(modBus);
        modBus.addListener(BoundaryMarker::registerPayloads);
        modBus.addListener(ModConfigEvent.Loading.class, Config::onConfigChanged);
        modBus.addListener(ModConfigEvent.Reloading.class, Config::onConfigChanged);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(SyncPayload.TYPE, SyncPayload.CODEC,
                (payload, ctx) -> ClientLines.apply(payload));
    }
}
