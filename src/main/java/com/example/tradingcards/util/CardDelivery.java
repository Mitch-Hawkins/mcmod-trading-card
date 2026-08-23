package com.example.tradingcards.util;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Puts a card in a player's hands, or on the floor in front of them if there is no room. */
public final class CardDelivery {
    /** Horizontal speed, in blocks per tick, given to cards that won't fit in the inventory. */
    private static final double SPEW_SPEED = 0.25;

    /** Upward kick, so spewed cards arc out instead of scraping along the floor. */
    private static final double SPEW_LIFT = 0.15;

    /** Width of the fan the spewed cards are spread across, in degrees. */
    private static final float SPEW_SPREAD_DEGREES = 40.0F;

    private CardDelivery() {}

    /**
     * Adds the card to the player's inventory, or spews it onto the ground in front of them when
     * there is no room. Cards are never destroyed by a full inventory.
     *
     * <p>{@link net.minecraft.world.entity.player.Inventory#add(ItemStack)} cannot be trusted to
     * report a full inventory: for a creative-mode player it empties the stack and returns
     * {@code true} even when nothing was stored. {@link InventorySpace#hasRoomFor} is asked first
     * instead, and anything the inventory did not actually take is spewed — which keeps the
     * behaviour identical in creative and survival.
     */
    public static void giveOrSpew(Player player, ItemStack stack) {
        if (InventorySpace.hasRoomFor(player, stack)) {
            player.getInventory().add(stack);
        }

        // Covers both "there was no room at all" and a partial insert.
        if (!stack.isEmpty()) {
            spew(player, stack);
        }
    }

    /**
     * Flings a card out in front of the player.
     *
     * <p>Deliberately not {@link Player#drop(ItemStack, boolean)}: that treats the card as
     * deliberately thrown away, which applies a two second pickup delay and fires
     * {@code ItemTossEvent}. An overflowing pack is not a toss, so this spawns the item directly
     * with a short pickup delay and a bit of spread, so several cards fan out rather than landing
     * on the same spot.
     */
    private static void spew(Player player, ItemStack stack) {
        RandomSource random = player.getRandom();

        // Yaw only, ignoring pitch: the cards should land on the ground ahead of the player
        // whether they happen to be looking at the sky or at their own boots.
        float yaw = (player.getYRot() + (random.nextFloat() - 0.5F) * SPEW_SPREAD_DEGREES)
                * Mth.DEG_TO_RAD;

        ItemEntity card = new ItemEntity(player.level(),
                player.getX(), player.getEyeY() - 0.3, player.getZ(), stack);
        card.setDeltaMovement(-Mth.sin(yaw) * SPEW_SPEED, SPEW_LIFT, Mth.cos(yaw) * SPEW_SPEED);
        // Shorter than the 40 ticks a manual toss uses: the player did not throw these away, so
        // they should be able to walk over and collect them straight away.
        card.setDefaultPickUpDelay();
        card.setThrower(player);
        player.level().addFreshEntity(card);
    }
}
