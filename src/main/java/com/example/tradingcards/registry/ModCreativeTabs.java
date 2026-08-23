package com.example.tradingcards.registry;

import com.example.tradingcards.TradingCardsMod;
import com.example.tradingcards.card.CardDefinition;
import com.example.tradingcards.card.CardLibrary;
import com.example.tradingcards.item.TradingCardItem;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's own creative tab: the booster pack, the binder, and every declared card. */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TradingCardsMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TRADING_CARDS_TAB =
            CREATIVE_MODE_TABS.register("trading_cards", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.tradingcards"))
                    .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
                    .icon(() -> ModItems.BOOSTER_PACK.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.BOOSTER_PACK.get());
                        output.accept(ModItems.CARD_BINDER.get());
                        // One stack per card in cards.json, in file order.
                        for (CardDefinition card : CardLibrary.allCards()) {
                            output.accept(TradingCardItem.stackOf(card));
                        }
                    })
                    .build());

    private ModCreativeTabs() {}

    public static void register(IEventBus modEventBus) {
        CREATIVE_MODE_TABS.register(modEventBus);
    }
}
