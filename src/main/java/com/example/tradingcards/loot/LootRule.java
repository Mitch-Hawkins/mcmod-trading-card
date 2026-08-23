package com.example.tradingcards.loot;

import java.util.List;
import java.util.regex.Pattern;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

/**
 * One rule from {@code config/tradingcards/loot.json}: which loot tables get booster packs, how
 * often, and how many.
 *
 * <p>Table patterns are full-match regular expressions against the loot table's id, so
 * {@code .*:chests/.*} covers every mod that follows the vanilla {@code chests/} convention while
 * {@code minecraft:chests/end_city_treasure} names exactly one table.
 *
 * @param id        name used only in logs, so a misbehaving rule can be identified
 * @param tables    compiled table-id patterns; a table matches if any of them match in full
 * @param chance    probability from 0 to 1 that this rule adds anything at all
 * @param minCount  fewest packs added when it fires
 * @param maxCount  most packs added when it fires
 */
public record LootRule(String id, List<Pattern> tables, float chance, int minCount, int maxCount) {

    /** Whether this rule governs the given loot table. */
    public boolean matches(ResourceLocation tableId) {
        String id = tableId.toString();
        for (Pattern pattern : this.tables) {
            if (pattern.matcher(id).matches()) {
                return true;
            }
        }
        return false;
    }

    /** How many packs to add this time, or zero if the roll failed. */
    public int rollCount(RandomSource random) {
        if (this.chance < 1.0F && random.nextFloat() >= this.chance) {
            return 0;
        }
        if (this.maxCount <= this.minCount) {
            return Math.max(0, this.minCount);
        }
        return this.minCount + random.nextInt(this.maxCount - this.minCount + 1);
    }
}
