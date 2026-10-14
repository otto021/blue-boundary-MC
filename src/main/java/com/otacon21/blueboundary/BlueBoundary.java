package com.otacon21.blueboundary;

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

@Mod(BlueBoundary.MODID)
public class BlueBoundary {
    public static final String MODID = "blue_boundary";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredItem<Item> PENCIL = ITEMS.register("pencil",
            () -> new PencilItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("principal",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.blue_boundary"))
                    .icon(() -> new ItemStack(PENCIL.get()))
                    .displayItems((params, out) -> {
                        out.accept(PENCIL.get());
                    })
                    .build());

    public BlueBoundary(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        ITEMS.register(modBus);
        TABS.register(modBus);
        modBus.addListener(BlueBoundary::registerPayloads);
        modBus.addListener(ModConfigEvent.Loading.class, Config::onConfigChanged);
        modBus.addListener(ModConfigEvent.Reloading.class, Config::onConfigChanged);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(SyncPayload.TYPE, SyncPayload.CODEC,
                (payload, ctx) -> ClientLines.apply(payload));
    }
}
