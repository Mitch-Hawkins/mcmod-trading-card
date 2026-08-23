package com.example.tradingcards.client;

import java.util.List;
import java.util.Optional;

import com.example.tradingcards.card.CardDefinition;
import com.example.tradingcards.item.TradingCardItem;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/**
 * A client-only screen that shows a single card blown up, as if held close to inspect it.
 *
 * <p>Cards that declare an {@code inspect_texture} are drawn from that artwork; the rest fall back
 * to the tinted item model, which keeps their archetype and rarity colours and their glint.
 */
public class CardInspectScreen extends Screen {
    /** Items render at 16x16 in the GUI, so this is the multiplier applied to that. */
    private static final float CARD_SCALE = 7.5F;

    private static final int ITEM_RENDER_SIZE = 16;

    /** Side length of the blown-up card, in screen pixels. */
    private static final int CARD_DISPLAY_SIZE = Math.round(ITEM_RENDER_SIZE * CARD_SCALE);

    /** Extra dimming drawn on top of the vanilla blurred background. */
    private static final int BACKDROP_COLOR = 0x80000000;

    private static final int LINE_HEIGHT = 11;
    private static final int CARD_TEXT_GAP = 10;
    private static final int HINT_GAP = 6;

    /** Keeps the card clear of the top edge when the text is too tall to centre. */
    private static final int TOP_MARGIN = 10;

    /** Widest the flavour text is allowed to wrap, before the screen width is taken into account. */
    private static final int MAX_TEXT_WIDTH = CARD_DISPLAY_SIZE + 60;

    private static final int TITLE_COLOR = 0xFFFFFF;
    private static final int DESCRIPTION_COLOR = 0xC0C0C0;
    private static final int SET_COLOR = 0x909090;
    private static final int HINT_COLOR = 0xA0A0A0;

    private static final Component CLOSE_HINT =
            Component.translatable("tradingcards.screen.close_hint");

    private final ItemStack card;

    public CardInspectScreen(ItemStack card) {
        super(card.getHoverName());
        this.card = card;
    }

    /** Inspecting a card should not pause a singleplayer world. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Draws the vanilla blurred/dimmed backdrop, then a little extra dimming so the card pops.
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.fill(0, 0, this.width, this.height, BACKDROP_COLOR);

        Optional<CardDefinition> definition = TradingCardItem.definitionOf(this.card);
        List<FormattedCharSequence> description = definition
                .filter(CardDefinition::hasDescription)
                .map(card -> this.font.split(Component.literal(card.description()), textWidth()))
                .orElse(List.of());
        boolean hasSetLine = definition.isPresent() && definition.get().hasSetInfo();

        // The card, its name, set line, flavour text and the close hint are measured as a single
        // block and that block is centred. Centring the card alone pushed long descriptions off the
        // bottom of the screen at higher GUI scales.
        int blockHeight = CARD_DISPLAY_SIZE
                + CARD_TEXT_GAP
                + LINE_HEIGHT
                + (hasSetLine ? LINE_HEIGHT : 0)
                + description.size() * LINE_HEIGHT
                + HINT_GAP + LINE_HEIGHT;

        int centerX = this.width / 2;
        int top = Math.max(TOP_MARGIN, (this.height - blockHeight) / 2);

        ResourceLocation artwork = definition.map(CardDefinition::inspectTexture).orElse(null);
        int cardCenterY = top + CARD_DISPLAY_SIZE / 2;
        if (artwork != null) {
            drawArtwork(guiGraphics, artwork, centerX, cardCenterY);
        } else {
            drawItem(guiGraphics, centerX, cardCenterY);
        }

        int y = top + CARD_DISPLAY_SIZE + CARD_TEXT_GAP;
        guiGraphics.drawCenteredString(this.font, this.title, centerX, y, TITLE_COLOR);
        y += LINE_HEIGHT;

        if (hasSetLine) {
            guiGraphics.drawCenteredString(this.font,
                    TradingCardItem.setLine(definition.get()), centerX, y, SET_COLOR);
            y += LINE_HEIGHT;
        }
        for (FormattedCharSequence line : description) {
            guiGraphics.drawCenteredString(this.font, line, centerX, y, DESCRIPTION_COLOR);
            y += LINE_HEIGHT;
        }

        guiGraphics.drawCenteredString(this.font, CLOSE_HINT, centerX, y + HINT_GAP, HINT_COLOR);
    }

    /** Flavour text wraps to roughly the card's width, but never wider than the screen allows. */
    private int textWidth() {
        return Math.min(this.width - 40, MAX_TEXT_WIDTH);
    }

    /**
     * Draws the whole of a bespoke artwork texture scaled into the card box.
     *
     * <p>The UV values are normalised against the declared texture size, so passing the same number
     * for the source size and the sampled region maps the entire image whatever its real
     * resolution — which means card art doesn't have to be any particular size.
     */
    private void drawArtwork(GuiGraphics guiGraphics, ResourceLocation artwork, int centerX,
            int centerY) {
        guiGraphics.blit(artwork,
                centerX - CARD_DISPLAY_SIZE / 2, centerY - CARD_DISPLAY_SIZE / 2,
                CARD_DISPLAY_SIZE, CARD_DISPLAY_SIZE,
                0.0F, 0.0F, ITEM_RENDER_SIZE, ITEM_RENDER_SIZE,
                ITEM_RENDER_SIZE, ITEM_RENDER_SIZE);
    }

    /** Renders the item itself, which keeps the archetype/rarity tint and the glint. */
    private void drawItem(GuiGraphics guiGraphics, int centerX, int centerY) {
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(centerX, centerY, 0.0F);
        guiGraphics.pose().scale(CARD_SCALE, CARD_SCALE, 1.0F);
        guiGraphics.renderItem(this.card, -ITEM_RENDER_SIZE / 2, -ITEM_RENDER_SIZE / 2);
        guiGraphics.pose().popPose();
    }

    /**
     * Closes on the player's bound inventory key in addition to Escape. A plain {@link Screen} only
     * handles Escape (see {@link #shouldCloseOnEsc()}), so the inventory key needs wiring by hand.
     */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.minecraft != null
                && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
