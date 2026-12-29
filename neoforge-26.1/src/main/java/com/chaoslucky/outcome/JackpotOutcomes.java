package com.chaoslucky.outcome;

import com.chaoslucky.config.ChaosLuckyConfig;
import com.chaoslucky.registry.ModItems;
import com.chaoslucky.util.ChaosUtil;
import com.chaoslucky.util.TickBudgetedBlockQueue;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class JackpotOutcomes {
	private JackpotOutcomes() {}

	public static void registerAll() {
		OutcomeRegistry.register(new LuckyOutcome("jackpot_arsenal", "Chaos Arsenal Drop", OutcomeTier.JACKPOT, 9, JackpotOutcomes::arsenal));
		OutcomeRegistry.register(new LuckyOutcome("jackpot_god_armor", "God-Tier Netherite Armor", OutcomeTier.JACKPOT, 7, JackpotOutcomes::godArmor));
		OutcomeRegistry.register(new LuckyOutcome("jackpot_mystery_totem", "Mystery Chaos Totem", OutcomeTier.JACKPOT, 8, JackpotOutcomes::mysteryTotem));
		OutcomeRegistry.register(new LuckyOutcome("jackpot_loot_fountain", "Diamond Loot Fountain", OutcomeTier.JACKPOT, 10, JackpotOutcomes::lootFountain));
		OutcomeRegistry.register(new LuckyOutcome("jackpot_supply_bunker", "Instant Supply Bunker", OutcomeTier.JACKPOT, 7, JackpotOutcomes::supplyBunker));
		OutcomeRegistry.register(new LuckyOutcome("jackpot_ally_squad", "Chaos Guardian Squad", OutcomeTier.JACKPOT, 8, JackpotOutcomes::allySquad));
		OutcomeRegistry.register(new LuckyOutcome("jackpot_buff_shower", "Overpowered Buff Shower", OutcomeTier.JACKPOT, 10, JackpotOutcomes::buffShower));
		OutcomeRegistry.register(new LuckyOutcome("jackpot_rare_swords", "Rare PvP Sword Cache", OutcomeTier.JACKPOT, 6, JackpotOutcomes::rareSwords));
		OutcomeRegistry.register(new LuckyOutcome("jackpot_gadget_kit", "Tactical Gadget Kit", OutcomeTier.JACKPOT, 9, JackpotOutcomes::gadgetKit));
		OutcomeRegistry.register(new LuckyOutcome("jackpot_diamond_spire", "Golden Diamond Spire", OutcomeTier.JACKPOT, 7, JackpotOutcomes::diamondSpire));
		OutcomeRegistry.register(new LuckyOutcome("jackpot_netherite_stash", "Netherite Treasure Chest", OutcomeTier.JACKPOT, 6, JackpotOutcomes::netheriteStash));
	}

	private static void announce(ServerPlayer player, String text) {
		ChaosUtil.sendTitle(player, Component.literal("★ JACKPOT! ★").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
			Component.literal(text).withStyle(ChatFormatting.GOLD), 3, 28, 8);
	}

	private static void launchCelebrationRocket(ServerLevel level, Vec3 pos, int color) {
		ItemStack fw = new ItemStack(Items.FIREWORK_ROCKET);
		FireworkExplosion exp = new FireworkExplosion(FireworkExplosion.Shape.LARGE_BALL, IntList.of(color, 0xFFD700), IntList.of(0xFFFFFF), true, true);
		fw.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(exp)));
		FireworkRocketEntity rocket = new FireworkRocketEntity(level, pos.x, pos.y, pos.z, fw);
		level.addFreshEntity(rocket);
	}

	private static void arsenal(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		announce(player, "Chaos Arsenal Dropped!");
		ChaosUtil.spawnDrop(level, c, new ItemStack(ModItems.CHAOS_SMG.get()), new Vec3(0.08, 0.36, 0.04));
		ChaosUtil.spawnDrop(level, c, new ItemStack(ModItems.RPG_LAUNCHER.get()), new Vec3(-0.08, 0.38, 0.04));
		ChaosUtil.spawnDrop(level, c, new ItemStack(ModItems.PLASMA_RIFLE.get()), new Vec3(0.0, 0.42, -0.08));
		ChaosUtil.spawnDrop(level, c, new ItemStack(ModItems.LIGHT_AMMO.get(), 64), new Vec3(0.1, 0.3, -0.06));
		ChaosUtil.spawnDrop(level, c, new ItemStack(ModItems.ROCKET_AMMO.get(), 8), new Vec3(-0.1, 0.3, -0.06));
		ChaosUtil.spawnDrop(level, c, new ItemStack(ModItems.ENERGY_CELL.get(), 8), new Vec3(0.05, 0.34, 0.1));
		launchCelebrationRocket(level, c, 0x00FF88);
	}

	private static void godArmor(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		var reg = level.registryAccess();
		announce(player, "God-Tier Armor Set!");

		ItemStack helm = ChaosUtil.enchant(reg, new ItemStack(Items.NETHERITE_HELMET), Enchantments.PROTECTION, 5);
		ChaosUtil.enchant(reg, helm, Enchantments.UNBREAKING, 3);
		ItemStack chest = ChaosUtil.enchant(reg, new ItemStack(Items.NETHERITE_CHESTPLATE), Enchantments.PROTECTION, 5);
		ChaosUtil.enchant(reg, chest, Enchantments.THORNS, 3);
		ChaosUtil.enchant(reg, chest, Enchantments.UNBREAKING, 3);
		ItemStack legs = ChaosUtil.enchant(reg, new ItemStack(Items.NETHERITE_LEGGINGS), Enchantments.PROTECTION, 5);
		ChaosUtil.enchant(reg, legs, Enchantments.UNBREAKING, 3);
		ItemStack boots = ChaosUtil.enchant(reg, new ItemStack(Items.NETHERITE_BOOTS), Enchantments.PROTECTION, 5);
		ChaosUtil.enchant(reg, boots, Enchantments.FEATHER_FALLING, 4);

		ChaosUtil.spawnDrop(level, c, helm, new Vec3(0.08, 0.38, 0));
		ChaosUtil.spawnDrop(level, c, chest, new Vec3(-0.08, 0.40, 0));
		ChaosUtil.spawnDrop(level, c, legs, new Vec3(0, 0.38, 0.08));
		ChaosUtil.spawnDrop(level, c, boots, new Vec3(0, 0.38, -0.08));
		ChaosUtil.spawnDrop(level, c, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 2), new Vec3(0.04, 0.44, 0.04));
		ChaosUtil.playSound(level, c, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.1f, 1.1f);
	}

	private static void mysteryTotem(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		announce(player, "Chaos Totem Unlocked!");
		ChaosUtil.spawnDrop(level, c, new ItemStack(ModItems.CHAOS_TOTEM.get()), new Vec3(0, 0.42, 0));
		ChaosUtil.spawnDrop(level, c, new ItemStack(Items.TOTEM_OF_UNDYING), new Vec3(0.08, 0.35, 0.08));
		player.giveExperiencePoints(120);
		level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, c.x, c.y + 0.5, c.z, 32, 0.6, 0.6, 0.6, 0.25);
		ChaosUtil.playSound(level, c, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.9f, 1.25f);
	}

	private static void lootFountain(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		announce(player, "Loot Fountain!");
		int cap = Math.min(12, ChaosLuckyConfig.get().maxDropsPerOutcome);
		ItemStack[] pool = {
			new ItemStack(Items.DIAMOND, 4),
			new ItemStack(Items.EMERALD, 6),
			new ItemStack(Items.GOLD_INGOT, 8),
			new ItemStack(Items.NETHERITE_INGOT, 1),
			new ItemStack(Items.GOLDEN_APPLE, 2),
			new ItemStack(ModItems.ENERGY_CELL.get(), 4)
		};
		var rng = level.getRandom();
		for (int i = 0; i < cap; i++) {
			ItemStack item = pool[i % pool.length].copy();
			double a = rng.nextDouble() * Math.PI * 2.0;
			ChaosUtil.spawnDrop(level, c.add(0, 0.4, 0), item, new Vec3(Math.cos(a) * 0.16, 0.42 + rng.nextDouble() * 0.2, Math.sin(a) * 0.16));
		}
		launchCelebrationRocket(level, c, 0x00FFFF);
	}

	private static void supplyBunker(ServerLevel level, ServerPlayer player, BlockPos pos) {
		announce(player, "Instant Supply Bunker!");
		BlockPos base = player.blockPosition();
		// Assemble compact 5x4x5 bunker via Tick-Budgeted Block Queue
		for (int dx = -2; dx <= 2; dx++) {
			for (int dy = -1; dy <= 3; dy++) {
				for (int dz = -2; dz <= 2; dz++) {
					BlockPos bp = base.offset(dx, dy, dz);
					boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
					boolean floor = dy == -1;
					boolean roof = dy == 3;
					if (floor || roof) {
						TickBudgetedBlockQueue.enqueue(level, bp, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
					} else if (wall) {
						boolean window = dy == 1 && (dx == 0 || dz == 0);
						boolean doorHole = dz == 2 && dx == 0 && (dy == 0 || dy == 1);
						if (doorHole) {
							TickBudgetedBlockQueue.enqueue(level, bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
						} else if (window) {
							TickBudgetedBlockQueue.enqueue(level, bp, Blocks.TINTED_GLASS.defaultBlockState(), Block.UPDATE_CLIENTS);
						} else {
							TickBudgetedBlockQueue.enqueue(level, bp, Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
						}
					} else if (dx == 0 && dz == -1 && dy == 0) {
						TickBudgetedBlockQueue.enqueue(level, bp, Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS, 0, false, () -> {
							if (level.getBlockEntity(bp) instanceof ChestBlockEntity chest) {
								chest.setItem(0, new ItemStack(ModItems.LUCKY_PISTOL.get()));
								chest.setItem(1, new ItemStack(ModItems.SCATTER_SHOTGUN.get()));
								chest.setItem(2, new ItemStack(ModItems.LIGHT_AMMO.get(), 64));
								chest.setItem(3, new ItemStack(ModItems.SHOTGUN_SHELL.get(), 32));
								chest.setItem(4, new ItemStack(ModItems.COMBAT_STIM.get(), 4));
								chest.setItem(5, new ItemStack(Items.GOLDEN_CARROT, 16));
								chest.setItem(6, new ItemStack(Items.GOLDEN_APPLE, 6));
								chest.setItem(7, new ItemStack(ModItems.FREEZE_GRENADE.get(), 4));
							}
						});
					} else if (dx == 0 && dz == 0 && dy == 2) {
						TickBudgetedBlockQueue.enqueue(level, bp, Blocks.SEA_LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
					} else {
						TickBudgetedBlockQueue.enqueue(level, bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
					}
				}
			}
		}
		ChaosUtil.playSound(level, Vec3.atCenterOf(base), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0f, 1.2f);
	}

	private static void allySquad(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		announce(player, "Guardian Squad Summoned!");
		IronGolem golem = EntityType.IRON_GOLEM.create(level, EntitySpawnReason.EVENT);
		if (golem != null) {
			golem.setPos(c.x + 1.5, c.y + 0.5, c.z);
			golem.setCustomName(Component.literal("Chaos Sentinel").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
			golem.setCustomNameVisible(true);
			level.addFreshEntity(golem);
		}
		int wolves = Math.min(3, ChaosLuckyConfig.get().maxMobsPerOutcome);
		for (int i = 0; i < wolves; i++) {
			Wolf wolf = EntityType.WOLF.create(level, EntitySpawnReason.EVENT);
			if (wolf != null) {
				wolf.setPos(c.x - 1.2 + i * 0.9, c.y + 0.4, c.z + 1.2);
				wolf.tame(player);
				wolf.setCustomName(Component.literal("Lucky Hound").withStyle(ChatFormatting.GOLD));
				level.addFreshEntity(wolf);
			}
		}
		ChaosUtil.playSound(level, c, SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1.0f, 1.3f);
	}

	private static void buffShower(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		announce(player, "Super Buff Shower!");
		player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 1));
		player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600, 1));
		player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 2));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 600, 1));
		player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0));
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, c.x, c.y + 1.0, c.z, 26, 1.0, 1.0, 1.0, 0.2);
		launchCelebrationRocket(level, c, 0xFF55FF);
	}

	private static void rareSwords(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		boolean frost = level.getRandom().nextBoolean();
		announce(player, frost ? "Frostfang Katana!" : "Thunder Edge!");
		ChaosUtil.spawnDrop(level, c, new ItemStack(frost ? ModItems.FROSTFANG_KATANA.get() : ModItems.THUNDER_EDGE.get()), new Vec3(0, 0.42, 0));
		ChaosUtil.spawnDrop(level, c, new ItemStack(ModItems.COMBAT_STIM.get(), 3), new Vec3(0.08, 0.34, 0));
		launchCelebrationRocket(level, c, frost ? 0x66EEFF : 0xFFEE33);
	}

	private static void gadgetKit(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		announce(player, "Tactical Gadget Kit!");
		ChaosUtil.spawnDrop(level, c, new ItemStack(ModItems.GRAPPLE_HOOK.get()), new Vec3(0.06, 0.38, 0.06));
		ChaosUtil.spawnDrop(level, c, new ItemStack(ModItems.JUMP_BOOTS.get()), new Vec3(-0.06, 0.40, 0.06));
		ChaosUtil.spawnDrop(level, c, new ItemStack(ModItems.KNOCKBACK_CANNON.get()), new Vec3(0, 0.42, -0.08));
		ChaosUtil.spawnDrop(level, c, new ItemStack(ModItems.CLUSTER_GRENADE.get(), 4), new Vec3(0.1, 0.32, -0.05));
		ChaosUtil.spawnDrop(level, c, new ItemStack(ModItems.VORTEX_GRENADE.get(), 4), new Vec3(-0.1, 0.32, -0.05));
		ChaosUtil.spawnDrop(level, c, new ItemStack(ModItems.FREEZE_GRENADE.get(), 4), new Vec3(0.05, 0.3, 0.1));
		ChaosUtil.spawnDrop(level, c, new ItemStack(ModItems.BOUNCE_GRENADE.get(), 4), new Vec3(-0.05, 0.3, 0.1));
		ChaosUtil.playSound(level, c, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.4f);
	}

	private static void diamondSpire(ServerLevel level, ServerPlayer player, BlockPos pos) {
		announce(player, "Treasure Spire!");
		for (int dy = 0; dy < 4; dy++) {
			Block block = switch (dy) {
				case 0 -> Blocks.GOLD_BLOCK;
				case 1 -> Blocks.EMERALD_BLOCK;
				case 2 -> Blocks.DIAMOND_BLOCK;
				default -> ModItems.JACKPOT_LUCKY_BLOCK.get() != null ? com.chaoslucky.registry.ModBlocks.JACKPOT_LUCKY_BLOCK.get() : Blocks.GOLD_BLOCK;
			};
			TickBudgetedBlockQueue.enqueue(level, pos.offset(0, dy, 0), block.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		launchCelebrationRocket(level, Vec3.atCenterOf(pos).add(0, 4, 0), 0x44FFAA);
	}

	private static void netheriteStash(ServerLevel level, ServerPlayer player, BlockPos pos) {
		announce(player, "Netherite Stash!");
		TickBudgetedBlockQueue.enqueue(level, pos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS, 0, false, () -> {
			if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
				chest.setItem(0, new ItemStack(Items.NETHERITE_INGOT, 4));
				chest.setItem(1, new ItemStack(Items.DIAMOND_BLOCK, 3));
				chest.setItem(2, new ItemStack(Items.ENDER_PEARL, 16));
				chest.setItem(3, new ItemStack(Items.EXPERIENCE_BOTTLE, 32));
				chest.setItem(4, new ItemStack(ModItems.ENERGY_CELL.get(), 16));
				chest.setItem(5, new ItemStack(ModItems.ROCKET_AMMO.get(), 12));
				chest.setItem(6, new ItemStack(ModItems.FREEZE_RAY.get()));
				chest.setItem(7, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 2));
			}
		});
		launchCelebrationRocket(level, Vec3.atCenterOf(pos), 0xAA44FF);
	}
}
