package com.example.tradingcards.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/**
 * Bridge from common item code into client-only rendering code.
 *
 * <p>Nothing in this class's signature references a client class, so it is only class-loaded when
 * one of its methods is actually called — which only happens behind a {@code level.isClientSide()}
 * check, and therefore never on a dedicated server.
 */
public final class ClientCardHooks {
    private ClientCardHooks() {}

    /** Opens the zoomed-in inspect screen for the given card. */
    public static void openCardInspectScreen(ItemStack stack) {
        Minecraft.getInstance().setScreen(new CardInspectScreen(stack.copy()));
    }
}
