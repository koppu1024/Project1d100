package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d10000;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 百面ダイス。
 * 右クリック(対象の有無を問わない)でワールド全体(全mob種・全ブロック・全MODconfig)の倍率を再ロールする。
 * 対象への左クリック(攻撃)時の処理は{@link ModEventHandlers#onAttackEntity}側で行う。
 */
public class DiceOfFateItem extends Item {
    public DiceOfFateItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide) {
            globalReroll(player);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            globalReroll(player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void globalReroll(Player player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        ServerLevel overworld = serverLevel.getServer().overworld();
        RollTable table = RollTable.get(overworld);
        table.rerollAll();
        ConfigMultiplier.applyAll(table);
        player.displayClientMessage(
                Component.literal("百面ダイスの力で、世界中のmob・ブロック・MOD設定の倍率がすべて再ロールされた!"), false);
    }
}
