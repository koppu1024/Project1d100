package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d10000;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.server.ServerLifecycleHooks;

/**
 * Mixinから倍率テーブルを安全に参照するための入口。
 * 稼働中のサーバー(シングルプレイの内蔵サーバーを含む)が存在しない場合は倍率1(無効)として扱う。
 */
public final class Project1d10000RollAccess {
    private Project1d10000RollAccess() {
    }

    public static int hardnessRoll(Block block) {
        RollTable table = resolveTable();
        return table == null ? 1 : table.getBlockHardnessRoll(block);
    }

    public static int resistanceRoll(Block block) {
        RollTable table = resolveTable();
        return table == null ? 1 : table.getBlockResistanceRoll(block);
    }

    private static RollTable resolveTable() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return null;
        }
        return RollTable.get(server.overworld());
    }
}
