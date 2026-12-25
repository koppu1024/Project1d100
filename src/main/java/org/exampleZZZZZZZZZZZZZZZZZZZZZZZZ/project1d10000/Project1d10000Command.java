package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d10000;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * /1d100 entity <対象> <ステータス>   対象individualの指定ステータスを再ロール(all可)
 * /1d100 block <ブロックID> <ステータス>  ブロック種類の指定ステータスを再ロール(hardness/resistance/drop/all)
 * /1d100 config <modid> <path>        config数値項目を再ロール
 * /1d100 reroll_all                   ワールド全体(百面ダイス右クリックと同じ)を再ロール
 */
public final class Project1d10000Command {
    private Project1d10000Command() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("1d100")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("entity")
                        .then(Commands.argument("target", EntityArgument.entity())
                                .then(Commands.argument("stat", StringArgumentType.word())
                                        .executes(Project1d10000Command::rerollEntity))))
                .then(Commands.literal("block")
                        .then(Commands.argument("block", ResourceLocationArgument.id())
                                .then(Commands.argument("stat", StringArgumentType.word())
                                        .executes(Project1d10000Command::rerollBlock))))
                .then(Commands.literal("config")
                        .then(Commands.argument("modid", StringArgumentType.word())
                                .then(Commands.argument("path", StringArgumentType.greedyString())
                                        .executes(Project1d10000Command::rerollConfig))))
                .then(Commands.literal("reroll_all")
                        .executes(Project1d10000Command::rerollAllCommand))
        );
    }

    private static int rerollEntity(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Entity target = EntityArgument.getEntity(ctx, "target");
        String stat = StringArgumentType.getString(ctx, "stat");
        if (!(target instanceof LivingEntity living)) {
            ctx.getSource().sendFailure(Component.literal("対象は生物である必要があります。"));
            return 0;
        }

        if (stat.equals("all")) {
            EntityRolls.Result result = EntityRolls.reroll(living);
            ctx.getSource().sendSuccess(() -> Component.literal(describe(living, result)), true);
            return 1;
        }

        Integer roll = EntityRolls.rerollStat(living, stat);
        if (roll == null) {
            ctx.getSource().sendFailure(Component.literal("そのステータスは再ロールできません: " + stat));
            return 0;
        }
        ctx.getSource().sendSuccess(
                () -> Component.literal(living.getName().getString() + " の " + stat + " は ×" + roll + " になりました。"),
                true);
        return 1;
    }

    private static int rerollBlock(CommandContext<CommandSourceStack> ctx) {
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "block");
        String stat = StringArgumentType.getString(ctx, "stat");
        Block block = ForgeRegistries.BLOCKS.getValue(id);
        if (block == null) {
            ctx.getSource().sendFailure(Component.literal("不明なブロックです: " + id));
            return 0;
        }

        ServerLevel overworld = ctx.getSource().getServer().overworld();
        RollTable table = RollTable.get(overworld);

        if (stat.equals("all")) {
            int hardness = table.rerollBlockStat(block, "hardness");
            int resistance = table.rerollBlockStat(block, "resistance");
            int drop = table.rerollBlockStat(block, "drop");
            ctx.getSource().sendSuccess(() -> Component.literal(
                    id + " : 硬度×" + hardness + " 爆発耐性×" + resistance + " ドロップ×" + drop), true);
            return 1;
        }

        if (!stat.equals("hardness") && !stat.equals("resistance") && !stat.equals("drop")) {
            ctx.getSource().sendFailure(Component.literal("そのステータスは再ロールできません: " + stat));
            return 0;
        }
        int roll = table.rerollBlockStat(block, stat);
        ctx.getSource().sendSuccess(
                () -> Component.literal(id + " の " + stat + " は ×" + roll + " になりました。"), true);
        return 1;
    }

    private static int rerollConfig(CommandContext<CommandSourceStack> ctx) {
        String modId = StringArgumentType.getString(ctx, "modid");
        String path = StringArgumentType.getString(ctx, "path");
        ServerLevel overworld = ctx.getSource().getServer().overworld();
        RollTable table = RollTable.get(overworld);

        boolean found = ConfigMultiplier.rerollOne(modId, path, table);
        if (!found) {
            ctx.getSource().sendFailure(Component.literal("そのconfig項目が見つかりません: " + modId + "." + path));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal(modId + "." + path + " を再ロールしました。"), true);
        return 1;
    }

    private static int rerollAllCommand(CommandContext<CommandSourceStack> ctx) {
        ServerLevel overworld = ctx.getSource().getServer().overworld();
        RollTable table = RollTable.get(overworld);
        table.rerollAll();
        ConfigMultiplier.applyAll(table);
        ctx.getSource().sendSuccess(() -> Component.literal("ワールド全体の倍率を再ロールしました。"), true);
        return 1;
    }

    private static String describe(LivingEntity living, EntityRolls.Result r) {
        return living.getName().getString() + " : HP×" + r.hp()
                + " 攻撃力×" + (r.attack() == null ? "-" : r.attack())
                + " 移動速度×" + r.speed()
                + " 防御力×" + r.armor()
                + " 防具強度×" + r.toughness()
                + " ドロップ×" + r.drop()
                + " 経験値×" + r.xp();
    }
}
