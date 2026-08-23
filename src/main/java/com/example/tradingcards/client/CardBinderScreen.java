package com.example.tradingcards.client;

import com.example.tradingcards.TradingCardsMod;
import com.example.tradingcards.menu.CardBinderMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * The Card Binder screen: one nine-pocket page at a time, with the player's inventory below.
 *
 * <p>Page turning is local to this screen — the menu holds every page's slots at all times and only
 * marks the current page's slots active, so flipping pages is instant and needs no server round
 * trip. Escape and the inventory key both close the screen via {@link AbstractContainerScreen}.
 */
public class CardBinderScreen extends AbstractContainerScreen<CardBinderMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TradingCardsMod.MOD_ID, "textures/gui/card_binder.png");

    private static final int WIDTH = 176;
    private static final int HEIGHT = 200;

    private static final int NAV_BUTTON_SIZE = 20;
    private static final int NAV_BUTTON_Y = 80;
    private static final int PREVIOUS_BUTTON_X = 30;
    private static final int NEXT_BUTTON_X = 126;
    private static final int LABEL_COLOR = 0x404040;

    private Button previousButton;
    private Button nextButton;

    public CardBinderScreen(CardBinderMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = WIDTH;
        this.imageHeight = HEIGHT;
        // AbstractContainerScreen derives this from the default height, so it needs recomputing.
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        this.previousButton = this.addRenderableWidget(
                Button.builder(Component.literal("<"), button -> this.turnPage(-1))
                        .bounds(this.leftPos + PREVIOUS_BUTTON_X, this.topPos + NAV_BUTTON_Y,
                                NAV_BUTTON_SIZE, NAV_BUTTON_SIZE)
                        .build());
        this.nextButton = this.addRenderableWidget(
                Button.builder(Component.literal(">"), button -> this.turnPage(1))
                        .bounds(this.leftPos + NEXT_BUTTON_X, this.topPos + NAV_BUTTON_Y,
                                NAV_BUTTON_SIZE, NAV_BUTTON_SIZE)
                        .build());
        this.updateButtons();
    }

    private void turnPage(int delta) {
        this.menu.setCurrentPage(this.menu.getCurrentPage() + delta);
        this.updateButtons();
    }

    private void updateButtons() {
        this.previousButton.active = this.menu.getCurrentPage() > 0;
        this.nextButton.active = this.menu.getCurrentPage() < this.menu.getPageCount() - 1;
    }

    /** Scrolling anywhere on the binder flips pages, like thumbing through a real one. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0.0) {
            this.turnPage(scrollY > 0.0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderLabels(guiGraphics, mouseX, mouseY);
        Component pageLabel = Component.translatable("tradingcards.binder.page",
                this.menu.getCurrentPage() + 1, this.menu.getPageCount());
        guiGraphics.drawString(this.font, pageLabel,
                (this.imageWidth - this.font.width(pageLabel)) / 2, NAV_BUTTON_Y + 6,
                LABEL_COLOR, false);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }
}
