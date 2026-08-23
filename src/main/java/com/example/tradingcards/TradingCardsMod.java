package com.example.tradingcards;

import com.example.tradingcards.config.CardConfigLoader;
import com.example.tradingcards.registry.ModCreativeTabs;
import com.example.tradingcards.registry.ModDataComponents;
import com.example.tradingcards.registry.ModItems;
import com.example.tradingcards.registry.ModLootModifiers;
import com.example.tradingcards.registry.ModMenus;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/** Entry point for the Trading Cards mod. */
@Mod(TradingCardsMod.MOD_ID)
public class TradingCardsMod {
    public static final String MOD_ID = "tradingcards";

    public TradingCardsMod(IEventBus modEventBus, ModContainer modContainer) {
        // Read the card set first: the creative tab and every tooltip depend on it, and it must be
        // in place before anything asks the library for a card.
        CardConfigLoader.load();

        ModDataComponents.register(modEventBus);
        ModItems.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModMenus.register(modEventBus);
        ModLootModifiers.register(modEventBus);
    }
}
