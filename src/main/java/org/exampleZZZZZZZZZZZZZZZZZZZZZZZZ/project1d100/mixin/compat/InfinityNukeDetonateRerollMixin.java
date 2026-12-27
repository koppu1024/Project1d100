package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100.mixin.compat;

import org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100.Project1d100RollAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Industrial Foregoingがロードされている場合にのみ適用される互換Mixin(project1d100-compat.mixins.json、
 * required=falseで登録)。InfinityNukeEntityのtick(SRG名: m_8119_)内で実際に爆発処理(ProcessExplosion)を
 * 開始する直前に割り込み、起爆範囲の倍率(InfinityNukeRadiusMixinが参照するもの)をその場で振り直す。
 * これにより「起爆するたびに毎回新しい1d100」になる。対象クラス・コンストラクタはどちらもVanilla/Forge
 * ではなくIndustrial Foregoing自身のものなのでremap=falseにしている。
 */
@Mixin(targets = "com.buuz135.industrial.entity.InfinityNukeEntity")
public abstract class InfinityNukeDetonateRerollMixin {

    @Inject(
            method = "m_8119_",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/buuz135/industrial/utils/explosion/ProcessExplosion;<init>(Lnet/minecraft/core/BlockPos;ILnet/minecraft/server/level/ServerLevel;ILjava/lang/String;)V",
                    remap = false
            ),
            remap = false
    )
    private void project1d100$rerollOnDetonate(CallbackInfo ci) {
        Project1d100RollAccess.rerollInfinityNukeRadius();
    }
}
