package com.example.tradingcards.pack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.example.tradingcards.card.CardDefinition;
import com.example.tradingcards.card.CardLibrary;
import com.example.tradingcards.card.PackRules;

import net.minecraft.util.RandomSource;

/**
 * Decides what is inside a booster pack.
 *
 * <p>The pack is built the way a real one is: most of it is filler rolled across the whole set, and
 * the last card is pulled from a separate, better table. Because {@link PackOpenings} reveals cards
 * in list order, that better card is always the one revealed last.
 */
public final class PackRoll {
    private PackRoll() {}

    /**
     * Rolls a whole pack. The returned list is in reveal order, so the final card sits last.
     *
     * <p>Returns fewer cards than {@link PackRules#cardsPerPack()} only if the card set cannot
     * supply them, and an empty list if it can supply nothing at all.
     */
    public static List<CardDefinition> roll(RandomSource random) {
        PackRules rules = CardLibrary.packRules();
        List<CardDefinition> pack = new ArrayList<>(rules.cardsPerPack());

        for (int i = 0; i < rules.ordinaryCardCount(); i++) {
            CardLibrary.randomWeighted(random).ifPresent(pack::add);
        }

        if (rules.hasFinalCardSlot() && rules.cardsPerPack() > 0) {
            rollFinalCard(rules, random).ifPresent(pack::add);
        }
        return pack;
    }

    /**
     * Rolls the final card: pick a rarity from the configured odds, then a card from that rarity.
     *
     * <p>Rarities that no card currently uses are skipped rather than producing an empty slot, so
     * removing every Mythic from {@code cards.json} quietly redistributes those odds instead of
     * shrinking packs. If none of the configured rarities can be filled, the card falls back to an
     * ordinary roll so the pack is never short.
     */
    private static Optional<CardDefinition> rollFinalCard(PackRules rules, RandomSource random) {
        int totalOdds = 0;
        for (Map.Entry<String, Integer> entry : rules.finalCardOdds().entrySet()) {
            if (!CardLibrary.cardsOfRarity(entry.getKey()).isEmpty()) {
                totalOdds += Math.max(0, entry.getValue());
            }
        }

        if (totalOdds <= 0) {
            return CardLibrary.randomWeighted(random);
        }

        int roll = random.nextInt(totalOdds);
        for (Map.Entry<String, Integer> entry : rules.finalCardOdds().entrySet()) {
            if (CardLibrary.cardsOfRarity(entry.getKey()).isEmpty()) {
                continue;
            }
            roll -= Math.max(0, entry.getValue());
            if (roll < 0) {
                return CardLibrary.randomOfRarity(entry.getKey(), random);
            }
        }
        return CardLibrary.randomWeighted(random);
    }
}
