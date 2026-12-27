package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100.mixin.compat;

import net.minecraft.world.item.ItemStack;
import org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100.Project1d100RollAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Industrial Foregoingがロードされている場合にのみ適用される互換Mixin(project1d100-compat.mixins.json、
 * required=falseで登録)。Infinity Nukeの起爆範囲(ItemInfinityNuke.getRadius)はconfigの数値ではなく
 * 装填燃料量とティアから算出されるJavaコード内の計算値のため、ConfigMultiplierでは倍率化できない。
 * Industrial Foregoingが導入されていない場合はターゲットクラスが存在せず、このMixinは単に無視される。
 */
@Mixin(targets = "com.buuz135.industrial.item.infinity.item.ItemInfinityNuke")
public abstract class InfinityNukeRadiusMixin {

    @Inject(method = "getRadius", at = @At("RETURN"), cancellable = true, remap = false)
    private static void project1d100$multiplyRadius(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        int roll = Project1d100RollAccess.infinityNukeRadiusRoll();
        if (roll != 1) {
            cir.setReturnValue(cir.getReturnValueI() * roll);
        }
    }
}
