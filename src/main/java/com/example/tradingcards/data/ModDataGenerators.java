package com.example.tradingcards.data;

import com.example.tradingcards.TradingCardsMod;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/** Hooks the mod's data providers into {@code ./gradlew runData}. */
@EventBusSubscriber(modid = TradingCardsMod.MOD_ID)
public final class ModDataGenerators {
    private ModDataGenerators() {}

    @SubscribeEvent
    public static void onGatherData(GatherDataEvent event) {
        event.getGenerator().addProvider(event.includeServer(),
                new ModLootModifierProvider(event.getGenerator().getPackOutput(),
                        event.getLookupProvider()));
        event.getGenerator().addProvider(event.includeServer(),
                new ModRecipeProvider(event.getGenerator().getPackOutput(),
                        event.getLookupProvider()));
    }
}
