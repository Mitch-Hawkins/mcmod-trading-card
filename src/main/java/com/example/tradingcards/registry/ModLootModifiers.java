package com.example.tradingcards.registry;

import com.example.tradingcards.TradingCardsMod;
import com.example.tradingcards.loot.AddBoosterPackModifier;
import com.mojang.serialization.MapCodec;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Global loot modifiers registered by the mod. */
public final class ModLootModifiers {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,
                    TradingCardsMod.MOD_ID);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>,
            MapCodec<AddBoosterPackModifier>> ADD_BOOSTER_PACK =
            LOOT_MODIFIERS.register("add_booster_pack", () -> AddBoosterPackModifier.CODEC);

    private ModLootModifiers() {}

    public static void register(IEventBus modEventBus) {
        LOOT_MODIFIERS.register(modEventBus);
    }
}
