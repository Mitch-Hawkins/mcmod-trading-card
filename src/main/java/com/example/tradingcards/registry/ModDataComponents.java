package com.example.tradingcards.registry;

import com.example.tradingcards.TradingCardsMod;
import com.mojang.serialization.Codec;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Data components attached to this mod's item stacks. */
public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, TradingCardsMod.MOD_ID);

    /**
     * Which card a trading card stack is. Every card in the game shares one registered item, and
     * this component is what distinguishes them, so the item registry never changes as cards are
     * added to or removed from {@code cards.json}.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> CARD_ID =
            COMPONENTS.registerComponentType("card", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    private ModDataComponents() {}

    public static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
    }
}
