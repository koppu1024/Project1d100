package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d10000;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * 1d10000倍率システムのイベント配線。
 * ・mobが世界に加わったら個体ごとの倍率をロールする
 * ・経験値ドロップに個体の倍率をかける
 * ・百面ダイスで対象を攻撃(左クリック)したら、攻撃を止めてその対象だけ振り直す
 * ・サーバー起動時に全MODのconfig数値へ倍率を適用し、停止時に元へ戻す
 * ・/1d100 コマンドを登録する
 */
public class ModEventHandlers {

    @SubscribeEvent
    public void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof LivingEntity living && !(living instanceof Player)) {
            EntityRolls.ensureRolled(living);
        }
    }

    @SubscribeEvent
    public void onLivingExperienceDrop(LivingExperienceDropEvent event) {
        int roll = EntityRolls.getXpRoll(event.getEntity());
        if (roll != 1) {
            event.setDroppedExperience(event.getDroppedExperience() * roll);
        }
    }

    @SubscribeEvent
    public void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        ItemStack mainHand = player.getMainHandItem();
        if (!(mainHand.getItem() instanceof DiceOfFateItem)) {
            return;
        }
        if (!(event.getTarget() instanceof LivingEntity target)) {
            return;
        }

        event.setCanceled(true);
        EntityRolls.Result result = EntityRolls.reroll(target);
        player.displayClientMessage(Component.literal(
                target.getName().getString() + " に百面ダイスを振り直した! "
                        + "HP×" + result.hp()
                        + " 攻撃力×" + (result.attack() == null ? "-" : result.attack())
                        + " 移動速度×" + result.speed()
                        + " 防御力×" + result.armor()
                        + " 防具強度×" + result.toughness()
                        + " ドロップ×" + result.drop()
                        + " 経験値×" + result.xp()
        ), false);
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        RollTable table = RollTable.get(event.getServer().overworld());
        ConfigMultiplier.applyAll(table);
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        ConfigMultiplier.revertAll();
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        Project1d10000Command.register(event.getDispatcher());
    }
}
