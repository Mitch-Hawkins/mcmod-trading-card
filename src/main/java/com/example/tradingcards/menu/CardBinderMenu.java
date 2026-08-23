package com.example.tradingcards.menu;

import com.example.tradingcards.item.CardBinderItem;
import com.example.tradingcards.item.TradingCardItem;
import com.example.tradingcards.registry.ModMenus;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Menu backing the Card Binder.
 *
 * <p>The binder's storage lives on the {@link ItemStack} itself, in the vanilla
 * {@code minecraft:container} data component, so it travels with the item when it is dropped,
 * stashed in a chest or handed to another player.
 *
 * <p>Paging is handled by giving the menu every slot up front ({@link #PAGE_COUNT} pages of
 * {@link #SLOTS_PER_PAGE}) and having each slot report {@link Slot#isActive()} only on its own
 * page. {@code AbstractContainerMenu} never consults {@code isActive}, so the page is purely a
 * client-side display concern and needs no packets; the server always sees the whole binder, which
 * is what makes shift-click fill across pages.
 */
public class CardBinderMenu extends AbstractContainerMenu {
    public static final int SLOTS_PER_PAGE = 9;
    public static final int PAGE_COUNT = 9;
    public static final int TOTAL_SLOTS = SLOTS_PER_PAGE * PAGE_COUNT;

    private static final int GRID_COLUMNS = 3;
    private static final int SLOT_SIZE = 18;
    private static final int GRID_LEFT = 62;
    private static final int GRID_TOP = 22;
    private static final int PLAYER_INVENTORY_LEFT = 8;
    private static final int PLAYER_INVENTORY_TOP = 117;
    private static final int HOTBAR_TOP = 175;

    private final ItemStack binderStack;
    private final SimpleContainer contents;
    private final InteractionHand hand;
    private final boolean serverSide;

    /** Raw {@link Inventory} index of the open binder, so it can't be moved out from under us. */
    private final int lockedInventoryIndex;

    /** Menu slot index showing the open binder, or -1 when it is in the off-hand. */
    private final int lockedMenuSlot;

    private int currentPage;

    /** Client-side constructor, invoked by the {@link net.minecraft.world.inventory.MenuType}. */
    public CardBinderMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf data) {
        this(containerId, playerInventory, data.readEnum(InteractionHand.class));
    }

    public CardBinderMenu(int containerId, Inventory playerInventory, InteractionHand hand) {
        super(ModMenus.CARD_BINDER.get(), containerId);
        Player player = playerInventory.player;

        this.hand = hand;
        this.binderStack = player.getItemInHand(hand);
        this.serverSide = !player.level().isClientSide();

        if (hand == InteractionHand.OFF_HAND) {
            this.lockedInventoryIndex = Inventory.SLOT_OFFHAND;
            // The off-hand has no slot in this menu, so there is nothing to lock on screen.
            this.lockedMenuSlot = -1;
        } else {
            this.lockedInventoryIndex = playerInventory.selected;
            this.lockedMenuSlot = TOTAL_SLOTS + 27 + playerInventory.selected;
        }

        this.contents = new SimpleContainer(TOTAL_SLOTS);
        this.binderStack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                .copyInto(this.contents.getItems());
        // Added after loading so the initial fill doesn't trigger a redundant write-back.
        this.contents.addListener(container -> this.saveToBinder());

        for (int page = 0; page < PAGE_COUNT; page++) {
            for (int i = 0; i < SLOTS_PER_PAGE; i++) {
                this.addSlot(new CardSlot(this.contents, page * SLOTS_PER_PAGE + i,
                        GRID_LEFT + (i % GRID_COLUMNS) * SLOT_SIZE,
                        GRID_TOP + (i / GRID_COLUMNS) * SLOT_SIZE,
                        page));
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9,
                        PLAYER_INVENTORY_LEFT + col * SLOT_SIZE,
                        PLAYER_INVENTORY_TOP + row * SLOT_SIZE));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col,
                    PLAYER_INVENTORY_LEFT + col * SLOT_SIZE, HOTBAR_TOP));
        }
    }

    public int getCurrentPage() {
        return this.currentPage;
    }

    public int getPageCount() {
        return PAGE_COUNT;
    }

    public void setCurrentPage(int page) {
        this.currentPage = Mth.clamp(page, 0, PAGE_COUNT - 1);
    }

    /** Total number of cards currently filed in the binder, across every page. */
    public int getStoredCardCount() {
        int count = 0;
        for (int i = 0; i < this.contents.getContainerSize(); i++) {
            if (!this.contents.getItem(i).isEmpty()) {
                count++;
            }
        }
        return count;
    }

    /** Writes the binder's contents back onto the item stack. Server-side only; the client's copy
     * of the stack is replaced by the server's anyway. */
    private void saveToBinder() {
        if (this.serverSide) {
            this.binderStack.set(DataComponents.CONTAINER,
                    ItemContainerContents.fromItems(this.contents.getItems()));
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.saveToBinder();
    }

    /** The menu stays open only while the very same binder stack is still held in the same hand. */
    @Override
    public boolean stillValid(Player player) {
        return this.binderStack.getItem() instanceof CardBinderItem
                && player.getItemInHand(this.hand) == this.binderStack;
    }

    /**
     * Blocks any interaction that would move the open binder out of the hand it was opened from.
     * Without this the player could pick the binder up, or hotbar-swap it away, while its menu is
     * still writing to that stack.
     */
    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId == this.lockedMenuSlot) {
            return;
        }
        // SWAP reads straight out of the Inventory by index, bypassing this menu's slots.
        if (clickType == ClickType.SWAP && button == this.lockedInventoryIndex) {
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index == this.lockedMenuSlot) {
            return ItemStack.EMPTY;
        }

        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < TOTAL_SLOTS) {
            // Binder -> player, filling from the hotbar backwards like vanilla containers do.
            if (!this.moveItemStackTo(stack, TOTAL_SLOTS, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, TOTAL_SLOTS, false)) {
            // Player -> binder, first free pocket across every page. Non-cards are rejected by
            // CardSlot#mayPlace, and the one-per-pocket limit spreads duplicates out.
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    /** A single pocket on a binder page: holds exactly one card, and only a card. */
    private class CardSlot extends Slot {
        private final int page;

        CardSlot(Container container, int index, int x, int y, int page) {
            super(container, index, x, y);
            this.page = page;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.getItem() instanceof TradingCardItem;
        }

        /** One card per pocket, so a page really does hold nine cards. */
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean isActive() {
            return this.page == CardBinderMenu.this.currentPage;
        }
    }
}
