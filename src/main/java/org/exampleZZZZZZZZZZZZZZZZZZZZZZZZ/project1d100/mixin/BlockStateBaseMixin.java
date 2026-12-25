package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100.Project1d100RollAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 全ブロック(MOD問わず)の採掘硬度に、そのブロック種類の1d100倍率をかける。
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {

    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void project1d100$multiplyDestroySpeed(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        BlockBehaviour.BlockStateBase self = (BlockBehaviour.BlockStateBase) (Object) this;
        Block block = self.getBlock();
        int roll = Project1d100RollAccess.hardnessRoll(block);
        if (roll != 1) {
            cir.setReturnValue(cir.getReturnValue() * roll);
        }
    }
}
