package com.example.tradingcards.card;

/**
 * A named collection of cards, declared in {@code config/tradingcards/sets.json}.
 *
 * <p>The size is what makes "#5/10" work. It is normally derived from how many cards actually
 * declare the set, so adding a card to a set is a one-line edit rather than a change to every card
 * already in it. A set may still state an explicit {@code size} when the set is only partly filled
 * in and should read as, say, "#5/120" from the start.
 *
 * @param id          key cards reference through their {@code set} field
 * @param displayName human-readable name shown in tooltips
 * @param size        number of cards in the set; 0 to print the number without a total
 */
public record CardSet(String id, String displayName, int size) {}
