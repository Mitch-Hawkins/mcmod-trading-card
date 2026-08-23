package com.example.tradingcards.data;

import java.util.concurrent.CompletableFuture;

import com.example.tradingcards.TradingCardsMod;
import com.example.tradingcards.loot.AddBoosterPackModifier;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;

/**
 * Generates the mod's global loot modifier file.
 *
 * <p>Generating it rather than hand-writing it means the JSON is produced by the very codec that
 * reads it back, so the modifier's registered type id and structure cannot drift apart from the
 * file that references them.
 */
public class ModLootModifierProvider extends GlobalLootModifierProvider {
    public ModLootModifierProvider(PackOutput output,
            CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, TradingCardsMod.MOD_ID);
    }

    @Override
    protected void start() {
        // No conditions: which tables actually receive packs is decided by
        // config/tradingcards/loot.json, so the rules can be retuned without a datapack.
        add("booster_packs", new AddBoosterPackModifier(new LootItemCondition[0]));
    }
}
