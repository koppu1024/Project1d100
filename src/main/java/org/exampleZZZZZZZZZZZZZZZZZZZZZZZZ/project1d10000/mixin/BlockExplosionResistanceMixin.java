package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d10000.mixin;

import net.minecraft.world.level.block.Block;
import org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d10000.Project1d10000RollAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 全ブロック(MOD問わず)の爆発耐性に、そのブロック種類の1d100倍率をかける。
 */
@Mixin(Block.class)
public abstract class BlockExplosionResistanceMixin {

    @Inject(method = "getExplosionResistance()F", at = @At("RETURN"), cancellable = true)
    private void project1d10000$multiplyExplosionResistance(CallbackInfoReturnable<Float> cir) {
        Block self = (Block) (Object) this;
        int roll = Project1d10000RollAccess.resistanceRoll(self);
        if (roll != 1) {
            cir.setReturnValue(cir.getReturnValue() * roll);
        }
    }
}
