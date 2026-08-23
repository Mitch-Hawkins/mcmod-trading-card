package com.example.tradingcards.registry;

import com.example.tradingcards.TradingCardsMod;
import com.example.tradingcards.item.BoosterPackItem;
import com.example.tradingcards.item.CardBinderItem;
import com.example.tradingcards.item.TradingCardItem;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All items registered by the mod. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(TradingCardsMod.MOD_ID);

    /**
     * The one item shared by every trading card. Which card a stack represents is carried in the
     * {@link ModDataComponents#CARD_ID} component, and its appearance comes from tinting the
     * shared template with its archetype and rarity colours.
     */
    public static final DeferredItem<TradingCardItem> TRADING_CARD =
            ITEMS.registerItem("trading_card", TradingCardItem::new, new Item.Properties());

    public static final DeferredItem<BoosterPackItem> BOOSTER_PACK = ITEMS.registerItem(
            "booster_pack", BoosterPackItem::new, new Item.Properties().stacksTo(16));

    /** Stacks to one: each binder carries its own contents, so they must stay distinguishable. */
    public static final DeferredItem<CardBinderItem> CARD_BINDER = ITEMS.registerItem(
            "card_binder", CardBinderItem::new, new Item.Properties().stacksTo(1));

    private ModItems() {}

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
