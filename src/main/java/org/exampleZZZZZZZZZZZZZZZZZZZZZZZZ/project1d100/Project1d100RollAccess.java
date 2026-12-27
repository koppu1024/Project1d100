package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.server.ServerLifecycleHooks;

/**
 * Mixinから倍率テーブルを安全に参照するための入口。
 * 稼働中のサーバー(シングルプレイの内蔵サーバーを含む)が存在しない場合は倍率1(無効)として扱う。
 */
public final class Project1d100RollAccess {
    private Project1d100RollAccess() {
    }

    public static int hardnessRoll(Block block) {
        RollTable table = resolveTable();
        return table == null ? 1 : table.getBlockHardnessRoll(block);
    }

    public static int resistanceRoll(Block block) {
        RollTable table = resolveTable();
        return table == null ? 1 : table.getBlockResistanceRoll(block);
    }

    /** Industrial ForegoingのInfinity Nuke起爆範囲に使う倍率。RollTableの「config」ロール枠を間借りする。 */
    public static int infinityNukeRadiusRoll() {
        RollTable table = resolveTable();
        return table == null ? 1 : table.getConfigRoll("industrialforegoing", "infinity_nuke_radius");
    }

    /** Infinity Nukeが起爆する瞬間に呼ばれ、起爆範囲の倍率をその場で振り直す。 */
    public static void rerollInfinityNukeRadius() {
        RollTable table = resolveTable();
        if (table != null) {
            table.rerollConfigStat("industrialforegoing", "infinity_nuke_radius");
        }
    }

    private static RollTable resolveTable() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return null;
        }
        return RollTable.get(server.overworld());
    }
}
