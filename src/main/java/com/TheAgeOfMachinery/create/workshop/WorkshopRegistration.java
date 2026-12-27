package com.TheAgeOfMachinery.create.workshop;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Objects;

public final class WorkshopRegistration
{
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("theageofmachinery");
    private static final DeferredItem<WorkshopRegistrarItem> REGISTRAR = ITEMS.registerItem("workshop_registrar", WorkshopRegistrarItem::new, new Item.Properties().stacksTo(1));

    private WorkshopRegistration()
    {
    }

    public static void register(IEventBus modBus)
    {
        ITEMS.register(modBus);
        modBus.addListener(WorkshopRegistration::creativeTab);
        NeoForge.EVENT_BUS.addListener(WorkshopCommands::register);
        NeoForge.EVENT_BUS.addListener(WorkshopInteractions::onLogout);
        NeoForge.EVENT_BUS.addListener(WorkshopInteractions::onServerStopped);
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event)
    {
        if (event.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) event.accept(Objects.requireNonNull(REGISTRAR.get()));
    }
}
