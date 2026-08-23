package com.example.tradingcards.card;

import javax.annotation.Nullable;

import net.minecraft.resources.ResourceLocation;

/**
 * One card, as declared in {@code config/tradingcards/cards.json}.
 *
 * <p>Cards are data, not code: every card in the game is an entry in that file, and the item they
 * all share carries only the {@link #id()} in a data component. That keeps the item registry fixed
 * no matter how many cards are declared.
 *
 * @param id             unique key, stored on the item stack
 * @param displayName    name shown in-game
 * @param archetypeId    key into {@code archetypes.json}
 * @param rarityId       key into {@code rarities.json}
 * @param description    flavour text shown in the tooltip and the inspect screen; may be blank
 * @param setId          key into {@code sets.json}; may be blank for a card in no set
 * @param number         this card's number within its set; 0 to omit
 * @param inspectTexture optional bespoke artwork for the inspect screen; the shared card template
 *                       is used when absent
 */
public record CardDefinition(
        String id,
        String displayName,
        String archetypeId,
        String rarityId,
        String description,
        String setId,
        int number,
        @Nullable ResourceLocation inspectTexture) {

    public boolean hasDescription() {
        return !this.description.isBlank();
    }

    public boolean hasSetInfo() {
        return !this.setId.isBlank() || this.number > 0;
    }
}
