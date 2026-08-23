package com.example.tradingcards.registry;

import com.example.tradingcards.TradingCardsMod;
import com.example.tradingcards.menu.CardBinderMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All menu types registered by the mod. */
public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, TradingCardsMod.MOD_ID);

    /** Created through NeoForge's factory so the opening hand can be sent to the client. */
    public static final DeferredHolder<MenuType<?>, MenuType<CardBinderMenu>> CARD_BINDER =
            MENUS.register("card_binder", () -> IMenuTypeExtension.create(CardBinderMenu::new));

    private ModMenus() {}

    public static void register(IEventBus modEventBus) {
        MENUS.register(modEventBus);
    }
}
