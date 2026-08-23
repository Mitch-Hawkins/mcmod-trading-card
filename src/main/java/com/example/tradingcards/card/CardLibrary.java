package com.example.tradingcards.card;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.util.RandomSource;

/**
 * The loaded card set: every archetype, rarity and card declared in the config files.
 *
 * <p>Populated once during mod construction by {@code CardConfigLoader} and read-only afterwards.
 * Lookups of unknown keys never fail — they fall back to an "unknown" placeholder — so a typo in
 * the config degrades one card rather than breaking the game.
 */
public final class CardLibrary {
    private static Map<String, CardArchetype> archetypes = Map.of();
    private static Map<String, CardSet> sets = Map.of();
    private static Map<String, List<CardDefinition>> cardsByRarity = Map.of();
    private static PackRules packRules = PackRules.DEFAULT;
    private static Map<String, CardRarity> rarities = Map.of();
    private static Map<String, CardDefinition> cardsById = Map.of();
    private static List<CardDefinition> cardsInOrder = List.of();
    private static int totalPackWeight;

    private CardLibrary() {}

    /** Replaces the loaded set. Called once, before items are handed out or rendered. */
    public static void replaceContents(Map<String, CardArchetype> loadedArchetypes,
            Map<String, CardRarity> loadedRarities,
            Map<String, CardSet> loadedSets,
            LinkedHashMap<String, CardDefinition> loadedCards,
            PackRules loadedPackRules) {
        archetypes = Map.copyOf(loadedArchetypes);
        sets = Map.copyOf(loadedSets);
        rarities = Map.copyOf(loadedRarities);
        cardsById = Map.copyOf(loadedCards);
        cardsInOrder = List.copyOf(loadedCards.values());
        packRules = loadedPackRules;
        totalPackWeight = cardsInOrder.stream()
                .mapToInt(card -> Math.max(0, rarityOf(card).packWeight()))
                .sum();

        Map<String, List<CardDefinition>> byRarity = new LinkedHashMap<>();
        for (CardDefinition card : cardsInOrder) {
            byRarity.computeIfAbsent(card.rarityId(), id -> new ArrayList<>()).add(card);
        }
        cardsByRarity = Map.copyOf(byRarity);
    }

    public static PackRules packRules() {
        return packRules;
    }

    /** Every card of one rarity, in declaration order. Empty if that rarity has no cards. */
    public static List<CardDefinition> cardsOfRarity(String rarityId) {
        return cardsByRarity.getOrDefault(rarityId, List.of());
    }

    /**
     * Picks a card uniformly from one rarity.
     *
     * <p>Unlike {@link #randomWeighted}, every card of the rarity is equally likely — the rarity
     * has already been decided by the caller, so the per-card weighting would only skew which card
     * of that tier comes out.
     */
    public static Optional<CardDefinition> randomOfRarity(String rarityId, RandomSource random) {
        List<CardDefinition> candidates = cardsOfRarity(rarityId);
        return candidates.isEmpty()
                ? Optional.empty()
                : Optional.of(candidates.get(random.nextInt(candidates.size())));
    }

    /** Every card, in the order they appear in {@code cards.json}. */
    public static List<CardDefinition> allCards() {
        return cardsInOrder;
    }

    public static Collection<CardArchetype> allArchetypes() {
        return archetypes.values();
    }

    public static Collection<CardRarity> allRarities() {
        return rarities.values();
    }

    public static Collection<CardSet> allSets() {
        return sets.values();
    }

    /** The set a card belongs to, empty when it declares none. */
    public static Optional<CardSet> setOf(CardDefinition card) {
        if (card.setId().isBlank()) {
            return Optional.empty();
        }
        // Sets referenced by a card but absent from sets.json are synthesised during loading, so
        // this only misses if the library was replaced without them.
        return Optional.ofNullable(sets.get(card.setId()));
    }

    public static Optional<CardDefinition> card(@Nullable String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(cardsById.get(id));
    }

    public static boolean hasArchetype(String id) {
        return archetypes.containsKey(id);
    }

    public static boolean hasRarity(String id) {
        return rarities.containsKey(id);
    }

    /** The card's archetype, or a grey placeholder if the config referenced a missing one. */
    public static CardArchetype archetypeOf(CardDefinition card) {
        CardArchetype archetype = archetypes.get(card.archetypeId());
        return archetype != null ? archetype : CardArchetype.unknown(card.archetypeId());
    }

    /** The card's rarity, or a grey placeholder if the config referenced a missing one. */
    public static CardRarity rarityOf(CardDefinition card) {
        CardRarity rarity = rarities.get(card.rarityId());
        return rarity != null ? rarity : CardRarity.unknown(card.rarityId());
    }

    public static boolean isEmpty() {
        return cardsInOrder.isEmpty();
    }

    /**
     * Whether {@link #randomWeighted} can actually return something — false when no cards are
     * declared, or when every declared card's rarity has a weight of zero.
     */
    public static boolean canRoll() {
        return !cardsInOrder.isEmpty() && totalPackWeight > 0;
    }

    /**
     * Picks a random card, weighted by its rarity's pack weight.
     *
     * <p>Returns empty when no cards are declared, or when every declared card has a weight of
     * zero — both of which are legitimate config states rather than errors.
     */
    public static Optional<CardDefinition> randomWeighted(RandomSource random) {
        if (cardsInOrder.isEmpty() || totalPackWeight <= 0) {
            return Optional.empty();
        }

        int roll = random.nextInt(totalPackWeight);
        for (CardDefinition card : cardsInOrder) {
            roll -= Math.max(0, rarityOf(card).packWeight());
            if (roll < 0) {
                return Optional.of(card);
            }
        }
        return Optional.of(cardsInOrder.get(cardsInOrder.size() - 1));
    }
}
