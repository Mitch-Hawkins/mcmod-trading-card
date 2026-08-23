package com.example.tradingcards.loot;

import com.example.tradingcards.card.CardLibrary;
import com.example.tradingcards.registry.ModItems;
import com.example.tradingcards.registry.ModLootModifiers;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Adds booster packs to loot tables that {@link LootRules} says should have them.
 *
 * <p>A global loot modifier is used rather than overriding the loot tables themselves, because
 * overriding would replace whatever another mod had put there. Modifiers stack, so this coexists
 * with anything else injecting into the same chest — and it applies to modded tables just as
 * readily as vanilla ones.
 *
 * <p>The modifier itself carries no conditions: it is asked about every table, and the rules in the
 * config decide. Matching is cached per table id so that stays cheap.
 */
public class AddBoosterPackModifier extends LootModifier {
    public static final MapCodec<AddBoosterPackModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> LootModifier.codecStart(instance).apply(instance, AddBoosterPackModifier::new));

    public AddBoosterPackModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot,
            LootContext context) {
        // Packs that cannot be opened are not worth finding.
        if (LootRules.isEmpty() || !CardLibrary.canRoll()) {
            return generatedLoot;
        }

        LootRule rule = LootRules.ruleFor(context.getQueriedLootTableId()).orElse(null);
        if (rule == null) {
            return generatedLoot;
        }

        int count = rule.rollCount(context.getRandom());
        if (count <= 0) {
            return generatedLoot;
        }

        ItemStack packs = new ItemStack(ModItems.BOOSTER_PACK.get(), count);
        // Respect the item's own stack limit rather than emitting an oversized stack.
        while (!packs.isEmpty()) {
            generatedLoot.add(packs.split(packs.getMaxStackSize()));
        }
        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return ModLootModifiers.ADD_BOOSTER_PACK.get();
    }
}
