package com.example.tradingcards.card;

/**
 * A card's archetype: which world or theme it belongs to.
 *
 * <p>Defined in {@code config/tradingcards/archetypes.json}. The colours are applied as tints to
 * the shared card template, so a new archetype needs nothing but an entry in that file.
 *
 * @param id           key used by cards to reference this archetype
 * @param displayName  human-readable name shown in tooltips
 * @param color        packed RGB tint for the card's face
 * @param accentColor  packed RGB tint for the emblem in the middle of the card
 */
public record CardArchetype(String id, String displayName, int color, int accentColor) {
    /** Stand-in used when a card references an archetype that isn't defined. */
    public static CardArchetype unknown(String id) {
        return new CardArchetype(id, id, 0x808080, 0xB0B0B0);
    }
}
