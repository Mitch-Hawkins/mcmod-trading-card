package com.example.tradingcards.card;

/**
 * How rare a card is.
 *
 * <p>Defined in {@code config/tradingcards/rarities.json}. Rarity drives the card's frame colour,
 * the colour its name is drawn in, whether it renders with the enchantment glint, and how often it
 * comes out of a booster pack.
 *
 * @param id           key used by cards to reference this rarity
 * @param displayName  human-readable name shown in tooltips
 * @param color        packed RGB, used for both the card frame tint and the item name
 * @param glint        whether cards of this rarity shimmer (without being enchanted)
 * @param packWeight   relative likelihood of being rolled by a booster pack; higher is commoner
 */
public record CardRarity(String id, String displayName, int color, boolean glint, int packWeight) {
    /** Stand-in used when a card references a rarity that isn't defined. */
    public static CardRarity unknown(String id) {
        return new CardRarity(id, id, 0xAAAAAA, false, 0);
    }
}
