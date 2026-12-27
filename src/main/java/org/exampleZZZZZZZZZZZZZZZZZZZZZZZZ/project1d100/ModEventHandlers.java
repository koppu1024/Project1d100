package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Map;

/**
 * 1d100倍率システムのイベント配線。
 * ・mob/プレイヤーが世界に加わったら個体ごとの倍率をロールする(初回のみ。以後は持ち越し)
 * ・経験値ドロップに個体の倍率をかける
 * ・ダメージを与えた/受けた側、双方の全Attributeを毎回振り直す(HPの全快はしない)
 * ・百面ダイスで対象を攻撃(左クリック)したら、攻撃を止めてその対象だけ振り直す(こちらはHP全快あり)
 * ・サーバー起動時に全MODのconfig数値へ倍率を適用し、停止時に元へ戻す
 * ・/1d100 コマンドを登録する
 */
public class ModEventHandlers {

    @SubscribeEvent
    public void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof LivingEntity living) {
            EntityRolls.ensureRolled(living);
        }
    }

    @SubscribeEvent
    public void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }
        EntityRolls.rerollOnDamage(event.getEntity());
        Entity attackerEntity = event.getSource().getEntity();
        if (attackerEntity instanceof LivingEntity attacker && attacker != event.getEntity()) {
            EntityRolls.rerollOnDamage(attacker);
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
        player.displayClientMessage(describeResult(target.getName().getString() + " に百面ダイスを振り直した! ", result), false);
    }

    /** EntityRolls.Resultの全Attribute・ドロップ・経験値ロールを並べたChat Componentを組み立てる。 */
    static MutableComponent describeResult(String prefix, EntityRolls.Result result) {
        MutableComponent message = Component.literal(prefix);
        for (Map.Entry<Attribute, Integer> entry : result.attributeRolls().entrySet()) {
            message = message.append(Component.translatable(entry.getKey().getDescriptionId()))
                    .append(Component.literal("×" + entry.getValue() + " "));
        }
        message = message.append(Component.literal(
                "ドロップ×" + result.drop() + " 経験値×" + result.xp() + " 魔法クールダウン1/" + result.cooldown()
                        + (result.l2Level() == null ? "" : " L2レベル×" + result.l2Level())));
        return message;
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
        Project1d100Command.register(event.getDispatcher());
    }
}
