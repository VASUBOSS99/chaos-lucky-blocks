package com.chaoslucky.command;

import com.chaoslucky.config.ChaosLuckyConfig;
import com.chaoslucky.outcome.LuckyOutcome;
import com.chaoslucky.outcome.OutcomeRegistry;
import com.chaoslucky.outcome.OutcomeTier;
import com.chaoslucky.progress.LuckyProgressData;
import com.chaoslucky.registry.ModItems;
import com.chaoslucky.util.ChaosUtil;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class ModCommands {
	private static final SuggestionProvider<CommandSourceStack> OUTCOME_SUGGESTIONS =
		(ctx, builder) -> SharedSuggestionProvider.suggest(OutcomeRegistry.allIds(), builder);

	private static final SuggestionProvider<CommandSourceStack> GIVE_CATEGORY_SUGGESTIONS =
		(ctx, builder) -> SharedSuggestionProvider.suggest(List.of("block", "gun", "sword", "gadget"), builder);

	private ModCommands() {}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(
			Commands.literal("chaoslucky")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(Commands.literal("give")
					.then(Commands.argument("category", StringArgumentType.word())
						.suggests(GIVE_CATEGORY_SUGGESTIONS)
						.executes(ctx -> giveCategory(ctx, StringArgumentType.getString(ctx, "category"), ctx.getSource().getPlayerOrException()))
						.then(Commands.argument("player", EntityArgument.player())
							.executes(ctx -> giveCategory(ctx, StringArgumentType.getString(ctx, "category"), EntityArgument.getPlayer(ctx, "player"))))))
				.then(Commands.literal("trigger")
					.then(Commands.argument("outcome_id", StringArgumentType.word())
						.suggests(OUTCOME_SUGGESTIONS)
						.executes(ctx -> triggerOutcome(ctx, StringArgumentType.getString(ctx, "outcome_id")))))
				.then(Commands.literal("list")
					.executes(ModCommands::listOutcomes))
				.then(Commands.literal("progress")
					.then(Commands.literal("reset")
						.executes(ctx -> resetProgress(ctx, ctx.getSource().getPlayerOrException()))
						.then(Commands.argument("player", EntityArgument.player())
							.executes(ctx -> resetProgress(ctx, EntityArgument.getPlayer(ctx, "player")))))
					.then(Commands.literal("set")
						.then(Commands.argument("count", IntegerArgumentType.integer(0, 10000))
							.executes(ctx -> setProgress(ctx, IntegerArgumentType.getInteger(ctx, "count"), ctx.getSource().getPlayerOrException()))
							.then(Commands.argument("player", EntityArgument.player())
								.executes(ctx -> setProgress(ctx, IntegerArgumentType.getInteger(ctx, "count"), EntityArgument.getPlayer(ctx, "player")))))))
		);
	}

	private static int giveCategory(CommandContext<CommandSourceStack> ctx, String category, ServerPlayer target) {
		switch (category.toLowerCase()) {
			case "block" -> {
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.CHAOS_LUCKY_BLOCK.get(), 16));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.DEADLY_LUCKY_BLOCK.get(), 8));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.JACKPOT_LUCKY_BLOCK.get(), 8));
			}
			case "gun" -> {
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.LUCKY_PISTOL.get()));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.SCATTER_SHOTGUN.get()));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.CHAOS_SMG.get()));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.RPG_LAUNCHER.get()));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.PLASMA_RIFLE.get()));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.FREEZE_RAY.get()));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.LIGHT_AMMO.get(), 64));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.SHOTGUN_SHELL.get(), 32));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.ROCKET_AMMO.get(), 12));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.ENERGY_CELL.get(), 16));
			}
			case "gadget" -> {
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.GRAPPLE_HOOK.get()));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.CLUSTER_GRENADE.get(), 8));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.VORTEX_GRENADE.get(), 8));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.FREEZE_GRENADE.get(), 8));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.BOUNCE_GRENADE.get(), 8));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.KNOCKBACK_CANNON.get()));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.JUMP_BOOTS.get()));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.CHAOS_TOTEM.get()));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.COMBAT_STIM.get(), 8));
			}
			case "sword" -> {
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.BLADE_OF_CHAOS.get()));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.FROSTFANG_KATANA.get()));
				ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.THUNDER_EDGE.get()));
			}
			default -> {
				ctx.getSource().sendFailure(Component.literal("Unknown category '" + category + "'. Use: block, gun, sword, or gadget."));
				return 0;
			}
		}
		ctx.getSource().sendSuccess(() -> Component.literal("Gave " + category + " kit to " + target.getName().getString()).withStyle(ChatFormatting.GREEN), true);
		return 1;
	}

	private static int triggerOutcome(CommandContext<CommandSourceStack> ctx, String outcomeId) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		ServerLevel level = player.level();
		return OutcomeRegistry.get(outcomeId).map(outcome -> {
			OutcomeRegistry.trigger(outcome, level, player, player.blockPosition());
			ctx.getSource().sendSuccess(() -> Component.literal("Triggered: " + outcome.id() + " (" + outcome.displayName() + ")").withStyle(outcome.tier().color()), false);
			return 1;
		}).orElseGet(() -> {
			ctx.getSource().sendFailure(Component.literal("Unknown outcome ID: " + outcomeId + ". Use /chaoslucky list."));
			return 0;
		});
	}

	private static int listOutcomes(CommandContext<CommandSourceStack> ctx) {
		ctx.getSource().sendSuccess(() -> Component.literal("=== Chaos Lucky Outcomes (" + OutcomeRegistry.size() + ") ===").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
		for (OutcomeTier tier : OutcomeTier.values()) {
			StringBuilder ids = new StringBuilder();
			for (LuckyOutcome outcome : OutcomeRegistry.all()) {
				if (outcome.tier() == tier) {
					if (!ids.isEmpty()) ids.append(", ");
					ids.append(outcome.id());
				}
			}
			String text = ids.toString();
			ctx.getSource().sendSuccess(() -> Component.literal(tier.displayName() + ": ").withStyle(tier.color(), ChatFormatting.BOLD)
				.append(Component.literal(text).withStyle(ChatFormatting.GRAY)), false);
		}
		return 1;
	}

	private static int resetProgress(CommandContext<CommandSourceStack> ctx, ServerPlayer target) {
		LuckyProgressData.get(target.level()).reset(target.getUUID());
		int max = ChaosLuckyConfig.get().milestoneCount;
		ChaosUtil.sendActionBar(target, Component.literal("Lucky Progress: 0 / " + max).withStyle(ChatFormatting.GOLD));
		ctx.getSource().sendSuccess(() -> Component.literal("Reset Lucky Progress for " + target.getName().getString()).withStyle(ChatFormatting.GREEN), true);
		return 1;
	}

	private static int setProgress(CommandContext<CommandSourceStack> ctx, int count, ServerPlayer target) {
		LuckyProgressData.get(target.level()).setCount(target.getUUID(), count);
		int max = ChaosLuckyConfig.get().milestoneCount;
		ChaosUtil.sendActionBar(target, Component.literal("Lucky Progress: " + count + " / " + max).withStyle(ChatFormatting.GOLD));
		ctx.getSource().sendSuccess(() -> Component.literal("Set Lucky Progress for " + target.getName().getString() + " to " + count).withStyle(ChatFormatting.GREEN), true);
		return 1;
	}
}
