package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d10000;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

/**
 * 全てのブロック破壊・mob討伐のドロップ数量に、1d100倍率をかけるGlobal Loot Modifier。
 * ブロック由来ならそのブロック種類のワールド倍率、mob由来ならその個体のドロップ倍率を使う。
 * MODを問わず全てのloot tableに適用される。
 */
public class DropMultiplierModifier extends LootModifier {
    public static final Codec<DropMultiplierModifier> CODEC =
            RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, DropMultiplierModifier::new));

    public DropMultiplierModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        ServerLevel level = context.getLevel();
        if (level == null) {
            return generatedLoot;
        }

        int roll = 1;
        BlockState blockState = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        Entity thisEntity = context.getParamOrNull(LootContextParams.THIS_ENTITY);
        if (blockState != null) {
            roll = RollTable.get(level.getServer().overworld()).getBlockDropRoll(blockState.getBlock());
        } else if (thisEntity instanceof LivingEntity living) {
            roll = EntityRolls.getDropRoll(living);
        }

        if (roll != 1) {
            for (ItemStack stack : generatedLoot) {
                stack.setCount(stack.getCount() * roll);
            }
        }
        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
