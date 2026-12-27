package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100;

import dev.xkmc.l2hostility.content.capability.mob.MobTraitCap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.fml.ModList;

/**
 * L2 Hostility(mobレベルMOD)との連携。Mixinは使わず、L2 Hostilityが公開しているCapability API
 * (MobTraitCap#getLevel/setLevel/clampLevel)を通常のJavaコードから直接呼び出すだけ。
 * 未導入環境ではisLoaded()がfalseになり、以降のメソッドは呼ばれない前提
 * (呼び出し元が必ずisLoaded()を先にチェックする設計)。
 */
public final class L2HostilityIntegration {
    private L2HostilityIntegration() {
    }

    private static final String NBT_ROOT = "Project1d100L2Hostility";
    private static final String NBT_ORIGINAL_LEVEL = "OriginalLevel";

    public static boolean isLoaded() {
        return ModList.get().isLoaded("l2hostility");
    }

    /**
     * 対象のL2 Hostilityレベルをrollで倍率化する。初回に記録した「元のレベル」を基準に毎回
     * 計算し直すため、ダメージ時リロール等で何度呼ばれても累積(複利的に増加)しない。
     * L2 Hostility未初期化(まだレベルが振られていない)の場合や、Capabilityが無い場合はnull。
     */
    public static Integer multiplyLevel(LivingEntity entity, int roll) {
        return entity.getCapability(MobTraitCap.CAPABILITY).resolve().map(cap -> {
            if (!cap.isInitialized()) {
                return (Integer) null;
            }
            CompoundTag root = entity.getPersistentData().getCompound(NBT_ROOT);
            int original;
            if (root.contains(NBT_ORIGINAL_LEVEL)) {
                original = root.getInt(NBT_ORIGINAL_LEVEL);
            } else {
                original = cap.getLevel();
                root.putInt(NBT_ORIGINAL_LEVEL, original);
                entity.getPersistentData().put(NBT_ROOT, root);
            }
            int newLevel = cap.clampLevel(entity, original * roll);
            cap.setLevel(entity, newLevel);
            return roll;
        }).orElse(null);
    }
}
