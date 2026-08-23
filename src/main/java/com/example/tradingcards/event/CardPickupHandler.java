package com.example.tradingcards.event;

import com.example.tradingcards.TradingCardsMod;
import com.example.tradingcards.util.InventorySpace;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/**
 * Stops this mod's items being destroyed when a player with a full inventory walks over them.
 *
 * <p>Vanilla's {@code ItemEntity#playerTouch} decides the pickup succeeded based on the return of
 * {@code Inventory#add}, which lies for creative-mode players: it empties the stack, reports
 * success, and the item entity is then discarded. The item looks picked up but is simply gone.
 *
 * <p>In survival this handler changes nothing — {@code add} already refuses and the item stays on
 * the ground. It only closes the creative-mode hole, and only for this mod's items, so vanilla and
 * other mods keep their usual behaviour.
 */
@EventBusSubscriber(modid = TradingCardsMod.MOD_ID)
public final class CardPickupHandler {
    private CardPickupHandler() {}

    @SubscribeEvent
    public static void onItemPickupPre(ItemEntityPickupEvent.Pre event) {
        ItemStack stack = event.getItemEntity().getItem();
        if (!isOwnItem(stack)) {
            return;
        }

        if (!InventorySpace.hasRoomFor(event.getPlayer(), stack)) {
            // Leave it on the ground rather than letting vanilla swallow it.
            event.setCanPickup(TriState.FALSE);
        }
    }

    /** Whether the stack is one of this mod's items (cards, booster packs, binders). */
    private static boolean isOwnItem(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id != null && id.getNamespace().equals(TradingCardsMod.MOD_ID);
    }
}
