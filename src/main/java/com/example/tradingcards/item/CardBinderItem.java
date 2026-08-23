package com.example.tradingcards.item;

import java.util.List;

import com.example.tradingcards.menu.CardBinderMenu;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/**
 * A binder that files trading cards across several nine-card pages.
 *
 * <p>Unlike the card inspect screen, this needs a real server-side menu: item movement has to be
 * validated and synchronised. The contents ride along on the item stack in the vanilla
 * {@code minecraft:container} component, so a dropped, chested or traded binder keeps its cards.
 */
public class CardBinderItem extends Item {
    public CardBinderItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            // The hand is sent to the client so its menu binds to the same stack.
            player.openMenu(
                    new SimpleMenuProvider(
                            (containerId, inventory, owner) -> new CardBinderMenu(containerId, inventory, hand),
                            stack.getHoverName()),
                    buffer -> buffer.writeEnum(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
            TooltipFlag flag) {
        tooltip.add(Component.translatable("tradingcards.tooltip.binder",
                storedCardCount(stack), CardBinderMenu.TOTAL_SLOTS).withStyle(ChatFormatting.GRAY));
    }

    /** How many cards are filed in the given binder stack. */
    public static int storedCardCount(ItemStack stack) {
        return (int) stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                .nonEmptyStream()
                .count();
    }
}
