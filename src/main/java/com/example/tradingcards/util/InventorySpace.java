package com.example.tradingcards.util;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Helpers for asking honest questions about how much room a player actually has. */
public final class InventorySpace {
    private InventorySpace() {}

    /**
     * Whether the player's inventory can genuinely store any part of the given stack.
     *
     * <p>This exists because {@link Inventory#add(ItemStack)} cannot be used to find out: for a
     * creative-mode player it empties the stack and returns {@code true} even when the inventory
     * was full, so callers that trust it end up silently destroying items.
     *
     * <p>The check mirrors {@code Inventory#addResource}, which stores something exactly when it
     * can find either a partially-filled stack of the same item (the selected hotbar slot, then
     * the off-hand, then the main inventory) or a completely empty slot.
     */
    public static boolean hasRoomFor(Player player, ItemStack stack) {
        Inventory inventory = player.getInventory();
        return inventory.getFreeSlot() != -1 || inventory.getSlotWithRemainingSpace(stack) != -1;
    }
}
