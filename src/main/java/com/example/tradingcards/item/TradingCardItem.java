package com.example.tradingcards.item;

import java.util.List;
import java.util.Optional;

import com.example.tradingcards.card.CardDefinition;
import com.example.tradingcards.card.CardLibrary;
import com.example.tradingcards.card.CardRarity;
import com.example.tradingcards.card.CardSet;
import com.example.tradingcards.client.ClientCardHooks;
import com.example.tradingcards.registry.ModDataComponents;
import com.example.tradingcards.registry.ModItems;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * The single item shared by every trading card.
 *
 * <p>A stack's identity lives entirely in the {@link ModDataComponents#CARD_ID} component: the name,
 * tooltip, colours and glint are all looked up from {@link CardLibrary} at display time. That is
 * what lets {@code cards.json} add or remove hundreds of cards without touching the item registry.
 */
public class TradingCardItem extends Item {
    public TradingCardItem(Properties properties) {
        super(properties);
    }

    /** Builds a stack representing the given card. */
    public static ItemStack stackOf(CardDefinition card) {
        ItemStack stack = new ItemStack(ModItems.TRADING_CARD.get());
        stack.set(ModDataComponents.CARD_ID.get(), card.id());
        return stack;
    }

    /** The card a stack represents, empty if it carries no or an unrecognised card id. */
    public static Optional<CardDefinition> definitionOf(ItemStack stack) {
        return CardLibrary.card(stack.get(ModDataComponents.CARD_ID.get()));
    }

    /** The raw card id on a stack, even when no matching card is currently declared. */
    public static String cardIdOf(ItemStack stack) {
        String id = stack.get(ModDataComponents.CARD_ID.get());
        return id == null ? "" : id;
    }

    /** Names the card in its rarity's colour, or flags it when its definition has gone missing. */
    @Override
    public Component getName(ItemStack stack) {
        Optional<CardDefinition> card = definitionOf(stack);
        if (card.isEmpty()) {
            String id = cardIdOf(stack);
            return Component.translatable("item.tradingcards.trading_card.unknown",
                    id.isEmpty() ? Component.translatable("item.tradingcards.trading_card") : id)
                    .withStyle(ChatFormatting.GRAY);
        }

        CardDefinition definition = card.get();
        return Component.literal(definition.displayName())
                .withStyle(colorOf(CardLibrary.rarityOf(definition)));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
            TooltipFlag flag) {
        Optional<CardDefinition> card = definitionOf(stack);
        if (card.isEmpty()) {
            tooltip.add(Component.translatable("tradingcards.tooltip.unknown_card", cardIdOf(stack))
                    .withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        CardDefinition definition = card.get();
        CardRarity rarity = CardLibrary.rarityOf(definition);
        tooltip.add(Component.translatable("tradingcards.tooltip.card",
                Component.literal(CardLibrary.archetypeOf(definition).displayName())
                        .withStyle(ChatFormatting.GRAY),
                Component.literal(rarity.displayName()).withStyle(colorOf(rarity))));

        if (definition.hasSetInfo()) {
            tooltip.add(setLine(definition).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (definition.hasDescription()) {
            tooltip.add(Component.literal(definition.description())
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    /**
     * "Base Set · #14/120", omitting whichever half the card didn't declare.
     *
     * <p>The total comes from the card's set rather than the card, so adding a card to a set does
     * not mean editing every card already in it.
     */
    public static MutableComponent setLine(CardDefinition card) {
        CardSet set = CardLibrary.setOf(card).orElse(null);
        int setSize = set == null ? 0 : set.size();

        MutableComponent number = card.number() > 0
                ? Component.translatable(setSize > 0
                        ? "tradingcards.tooltip.card_number_of"
                        : "tradingcards.tooltip.card_number",
                        card.number(), setSize)
                : Component.empty();

        if (set == null) {
            return number;
        }
        if (card.number() <= 0) {
            return Component.literal(set.displayName());
        }
        return Component.translatable("tradingcards.tooltip.card_set", set.displayName(), number);
    }

    /** Mythic and Gold style rarities shimmer without carrying any actual enchantment. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return definitionOf(stack)
                .map(card -> CardLibrary.rarityOf(card).glint())
                .orElse(false);
    }

    /** Opens the inspect screen. Client-only: there is nothing to sync. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            ClientCardHooks.openCardInspectScreen(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Turns a rarity's packed RGB into a text style. */
    public static Style colorOf(CardRarity rarity) {
        return Style.EMPTY.withColor(TextColor.fromRgb(rarity.color()));
    }
}
