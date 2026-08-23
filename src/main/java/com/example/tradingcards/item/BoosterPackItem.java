package com.example.tradingcards.item;

import java.util.List;

import com.example.tradingcards.card.CardDefinition;
import com.example.tradingcards.card.CardLibrary;
import com.example.tradingcards.pack.PackOpenings;
import com.example.tradingcards.pack.PackRoll;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A consumable pack that yields a handful of random cards.
 *
 * <p>Deliberately not a food item: it has no {@code FoodProperties}, so there is no eating
 * animation or hunger restoration. Right-clicking tears the pack open immediately;
 * {@link PackRoll} decides the contents and {@link PackOpenings} hands them over one at a time.
 */
public class BoosterPackItem extends Item {
    /** Breathing room between the last card appearing and the pack becoming usable again. */
    private static final int COOLDOWN_AFTER_REVEAL_TICKS = 20;

    public BoosterPackItem(Properties properties) {
        super(properties);
    }

    /**
     * Cooldown applied after opening a pack, in ticks (20 ticks = 1 second).
     *
     * <p>Derived from the reveal so the two cannot drift apart: it always outlasts the last card by
     * {@link #COOLDOWN_AFTER_REVEAL_TICKS}, whatever pack size the config asks for.
     */
    public static int cooldownTicks() {
        return PackOpenings.revealDurationTicks(CardLibrary.packRules().cardsPerPack())
                + COOLDOWN_AFTER_REVEAL_TICKS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // With no cards declared, or every rarity weighted zero, there is nothing to open. Leave
        // the pack alone rather than consuming it for nothing.
        if (!CardLibrary.canRoll()) {
            return InteractionResultHolder.pass(stack);
        }

        // Applied on both sides so the client predicts the cooldown overlay without waiting for
        // the server.
        player.getCooldowns().addCooldown(this, cooldownTicks());

        if (player instanceof ServerPlayer serverPlayer) {
            List<CardDefinition> cards = PackRoll.roll(player.getRandom());

            // consume() respects creative mode, where the stack should not shrink.
            stack.consume(1, player);

            // The pack tearing open; each card then announces itself as it is revealed.
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.PLAYERS, 0.9F, 0.8F);

            PackOpenings.begin(serverPlayer, cards);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
