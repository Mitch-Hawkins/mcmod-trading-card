package com.example.tradingcards.card;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * How a booster pack is put together, from {@code config/tradingcards/pack.json}.
 *
 * <p>Most of a pack is rolled the ordinary way: every card in the set weighted by its rarity. The
 * final card — the one revealed last — is instead rolled against {@link #finalCardOdds}, which
 * picks a rarity outright and then a card uniformly from within it. That is the "rare slot" a real
 * booster pack guarantees, and it is why the last card of a pack is the one worth waiting for.
 *
 * @param cardsPerPack   how many cards a pack yields
 * @param finalCardOdds  rarity id to relative chance for the final card; empty rolls the final
 *                       card the same way as all the others
 */
public record PackRules(int cardsPerPack, Map<String, Integer> finalCardOdds) {
    public static final PackRules DEFAULT = new PackRules(5, Map.of());

    public PackRules {
        cardsPerPack = Math.max(0, cardsPerPack);
        // LinkedHashMap rather than Map.copyOf: declaration order is kept so logs and any
        // future display of the odds read the way the config file was written.
        finalCardOdds = Collections.unmodifiableMap(new LinkedHashMap<>(finalCardOdds));
    }

    /** Whether the last card of a pack gets its own, better, roll. */
    public boolean hasFinalCardSlot() {
        return !this.finalCardOdds.isEmpty();
    }

    /** How many cards are rolled the ordinary way, before the final card. */
    public int ordinaryCardCount() {
        return this.hasFinalCardSlot() ? Math.max(0, this.cardsPerPack - 1) : this.cardsPerPack;
    }
}
