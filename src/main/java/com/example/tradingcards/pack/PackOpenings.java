package com.example.tradingcards.pack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

import com.example.tradingcards.TradingCardsMod;
import com.example.tradingcards.card.CardDefinition;
import com.example.tradingcards.item.TradingCardItem;
import com.example.tradingcards.util.CardDelivery;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Reveals a booster pack's cards one at a time instead of all at once.
 *
 * <p>The pack's whole contents are rolled when it is opened — the outcome is settled at that
 * moment, as with a real pack — but the cards are handed over on a timer so they arrive one by
 * one. Each reveal plays a slightly higher-pitched note than the last.
 *
 * <p>State is intentionally transient and server-side. If a player logs out mid-reveal the
 * outstanding cards are handed over immediately, which is safe because
 * {@link PlayerEvent.PlayerLoggedOutEvent} is fired before the player's inventory is saved.
 */
@EventBusSubscriber(modid = TradingCardsMod.MOD_ID)
public final class PackOpenings {
    /** Ticks between one card being revealed and the next (20 ticks = 1 second). */
    public static final int TICKS_BETWEEN_CARDS = 10;

    /** Volume of each reveal note. */
    private static final float REVEAL_VOLUME = 0.8F;

    /** Pitch of the first card revealed; each later card steps up from here. */
    private static final float FIRST_REVEAL_PITCH = 1.0F;

    private static final float REVEAL_PITCH_STEP = 0.08F;

    /** Minecraft clamps sound pitch to 2.0, so a very large pack must not run past it. */
    private static final float MAX_REVEAL_PITCH = 2.0F;

    private static final List<Reveal> IN_PROGRESS = new ArrayList<>();

    private PackOpenings() {}

    /** Queues a pack's cards to be handed over one at a time, starting on the next tick. */
    public static void begin(ServerPlayer player, List<CardDefinition> cards) {
        if (!cards.isEmpty()) {
            IN_PROGRESS.add(new Reveal(player.getUUID(), cards));
        }
    }

    /** How long a full reveal takes, from the first card to the last. */
    public static int revealDurationTicks(int cardCount) {
        return Math.max(0, cardCount - 1) * TICKS_BETWEEN_CARDS;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (IN_PROGRESS.isEmpty()) {
            return;
        }

        Iterator<Reveal> reveals = IN_PROGRESS.iterator();
        while (reveals.hasNext()) {
            Reveal reveal = reveals.next();
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(reveal.playerId);
            if (player == null) {
                // The logout handler normally drains these first; this only catches strays.
                reveals.remove();
                continue;
            }

            if (--reveal.ticksUntilNext > 0) {
                continue;
            }

            revealNext(player, reveal);
            if (reveal.remaining.isEmpty()) {
                reveals.remove();
            } else {
                reveal.ticksUntilNext = TICKS_BETWEEN_CARDS;
            }
        }
    }

    /** Hands over everything still owed, so logging out mid-reveal cannot cost a player cards. */
    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        IN_PROGRESS.removeIf(reveal -> {
            if (!reveal.playerId.equals(player.getUUID())) {
                return false;
            }
            while (!reveal.remaining.isEmpty()) {
                CardDelivery.giveOrSpew(player, TradingCardItem.stackOf(reveal.remaining.poll()));
            }
            return true;
        });
    }

    /** Nothing should carry over into the next world loaded in this session. */
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        IN_PROGRESS.clear();
    }

    private static void revealNext(ServerPlayer player, Reveal reveal) {
        CardDefinition card = reveal.remaining.poll();
        if (card == null) {
            return;
        }

        CardDelivery.giveOrSpew(player, TradingCardItem.stackOf(card));

        int position = reveal.totalCards - reveal.remaining.size();
        float pitch = Math.min(MAX_REVEAL_PITCH,
                FIRST_REVEAL_PITCH + REVEAL_PITCH_STEP * (position - 1));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, REVEAL_VOLUME, pitch);
    }

    /** One pack part-way through being revealed. */
    private static final class Reveal {
        private final UUID playerId;
        private final Deque<CardDefinition> remaining;
        private final int totalCards;

        /** Counts down each tick; the next card is handed over when it reaches zero. */
        private int ticksUntilNext = 1;

        private Reveal(UUID playerId, List<CardDefinition> cards) {
            this.playerId = playerId;
            this.remaining = new ArrayDeque<>(cards);
            this.totalCards = cards.size();
        }
    }
}
