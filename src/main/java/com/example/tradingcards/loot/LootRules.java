package com.example.tradingcards.loot;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.resources.ResourceLocation;

/**
 * The loot injection rules, loaded from {@code config/tradingcards/loot.json}.
 *
 * <p>Rules are ordered and the <strong>first</strong> one matching a table wins, so a specific rule
 * placed above a broad one overrides it rather than stacking with it. That keeps a treasure chest
 * from being counted twice by both its own rule and a catch-all.
 *
 * <p>The modifier that consults this runs for every loot table the game rolls, so matches are
 * cached per table id. Loot can be rolled from worker threads during world generation, hence the
 * concurrent map.
 */
public final class LootRules {
    private static List<LootRule> rules = List.of();
    private static Map<ResourceLocation, Optional<LootRule>> matchCache = new ConcurrentHashMap<>();

    private LootRules() {}

    public static void replaceContents(List<LootRule> loadedRules) {
        rules = List.copyOf(loadedRules);
        matchCache = new ConcurrentHashMap<>();
    }

    public static List<LootRule> all() {
        return rules;
    }

    public static boolean isEmpty() {
        return rules.isEmpty();
    }

    /** The first rule governing this table, or empty if none do. */
    public static Optional<LootRule> ruleFor(ResourceLocation tableId) {
        if (rules.isEmpty()) {
            return Optional.empty();
        }
        return matchCache.computeIfAbsent(tableId, id -> rules.stream()
                .filter(rule -> rule.matches(id))
                .findFirst());
    }
}
