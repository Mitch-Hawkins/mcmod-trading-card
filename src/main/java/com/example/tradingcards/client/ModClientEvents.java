package com.example.tradingcards.client;

import com.example.tradingcards.TradingCardsMod;
import com.example.tradingcards.registry.ModItems;
import com.example.tradingcards.registry.ModMenus;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client-only mod bus event handlers. The bus is inferred from each event's type. */
@EventBusSubscriber(modid = TradingCardsMod.MOD_ID, value = Dist.CLIENT)
public final class ModClientEvents {
    private ModClientEvents() {}

    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.CARD_BINDER.get(), CardBinderScreen::new);
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(new CardItemColor(), ModItems.TRADING_CARD.get());
    }
}
