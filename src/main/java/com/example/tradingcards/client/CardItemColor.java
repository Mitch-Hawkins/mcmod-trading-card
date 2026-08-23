package com.example.tradingcards.client;

import com.example.tradingcards.card.CardArchetype;
import com.example.tradingcards.card.CardDefinition;
import com.example.tradingcards.card.CardLibrary;
import com.example.tradingcards.item.TradingCardItem;

import net.minecraft.client.color.item.ItemColor;
import net.minecraft.world.item.ItemStack;

/**
 * Colours the shared card template per card.
 *
 * <p>The card model is {@code item/generated} with three layers, and vanilla's model generator
 * assigns each layer a tint index equal to its layer number. The template textures are greyscale,
 * so tinting them with the card's archetype and rarity colours produces every card's look from one
 * set of textures — which is what makes archetypes and rarities configurable data rather than code.
 */
public class CardItemColor implements ItemColor {
    /** layer0: the card face, tinted with the archetype's colour. */
    private static final int FACE_LAYER = 0;

    /** layer1: the border, tinted with the rarity's colour. */
    private static final int FRAME_LAYER = 1;

    /** layer2: the emblem in the middle, tinted with the archetype's accent colour. */
    private static final int EMBLEM_LAYER = 2;

    /** Opaque white: leaves the texture's own colours untouched. */
    private static final int NO_TINT = 0xFFFFFFFF;

    @Override
    public int getColor(ItemStack stack, int tintIndex) {
        CardDefinition card = TradingCardItem.definitionOf(stack).orElse(null);
        if (card == null) {
            return NO_TINT;
        }

        CardArchetype archetype = CardLibrary.archetypeOf(card);
        // The item renderer reads alpha from this value as well as RGB, so every branch has to
        // set full alpha or the layer renders invisible.
        return switch (tintIndex) {
            case FACE_LAYER -> 0xFF000000 | archetype.color();
            case FRAME_LAYER -> 0xFF000000 | CardLibrary.rarityOf(card).color();
            case EMBLEM_LAYER -> 0xFF000000 | archetype.accentColor();
            default -> NO_TINT;
        };
    }
}
