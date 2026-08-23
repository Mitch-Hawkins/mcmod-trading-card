package com.example.tradingcards.loot;

import com.example.tradingcards.TradingCardsMod;
import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import org.slf4j.Logger;

/**
 * Logs the active loot injection rules when a world loads.
 *
 * <p>Worth the one line: loot injection failing is otherwise completely silent — no packs simply
 * looks the same as bad luck — and this states plainly what the server believes the rules are.
 */
@EventBusSubscriber(modid = TradingCardsMod.MOD_ID)
public final class LootInjectionReport {
    private static final Logger LOGGER = LogUtils.getLogger();

    private LootInjectionReport() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (LootRules.isEmpty()) {
            LOGGER.info("Loot injection is off: no rules in loot.json");
            return;
        }
        for (LootRule rule : LootRules.all()) {
            LOGGER.info("Loot injection '{}': {}% chance of {}-{} booster pack(s), {} table pattern(s)",
                    rule.id(), Math.round(rule.chance() * 100), rule.minCount(), rule.maxCount(),
                    rule.tables().size());
        }
    }
}
