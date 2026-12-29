package com.chaoslucky.outcome;

import com.chaoslucky.config.ChaosLuckyConfig;
import com.chaoslucky.util.ChaosUtil;
import com.chaoslucky.util.TelegraphScheduler;
import com.chaoslucky.util.TickBudgetedBlockQueue;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * 10 Killing / Deadly traps — EVERY single one gives a dramatic 0.8s-1.5s telegraph
 * (sound + particle + title/subtitle) before firing so it feels classic and fair!
 */
public final class DeadlyOutcomes {
	private DeadlyOutcomes() {}

	public static void registerAll() {
		OutcomeRegistry.register(new LuckyOutcome("deadly_anvil_rain", "Anvil Ceiling Rain", OutcomeTier.DEADLY, 9, DeadlyOutcomes::anvilRain));
		OutcomeRegistry.register(new LuckyOutcome("deadly_obsidian_lava_cage", "Obsidian Lava Cage", OutcomeTier.DEADLY, 8, DeadlyOutcomes::obsidianLavaCage));
		OutcomeRegistry.register(new LuckyOutcome("deadly_iron_tnt_cage", "Iron TNT Drop Cage", OutcomeTier.DEADLY, 8, DeadlyOutcomes::ironTntCage));
		OutcomeRegistry.register(new LuckyOutcome("deadly_charged_creeper_ambush", "Charged Creeper Ambush", OutcomeTier.DEADLY, 7, DeadlyOutcomes::chargedCreepers));
		OutcomeRegistry.register(new LuckyOutcome("deadly_pit_trap", "Deep Spike Pit Trap", OutcomeTier.DEADLY, 8, DeadlyOutcomes::pitTrap));
		OutcomeRegistry.register(new LuckyOutcome("deadly_tnt_spiral", "Rigged TNT Spiral", OutcomeTier.DEADLY, 9, DeadlyOutcomes::tntSpiral));
		OutcomeRegistry.register(new LuckyOutcome("deadly_arrow_volley_dome", "Deadly Arrow Volley Dome", OutcomeTier.DEADLY, 8, DeadlyOutcomes::arrowVolleyDome));
		OutcomeRegistry.register(new LuckyOutcome("deadly_lightning_execution", "Triple Smite Execution", OutcomeTier.DEADLY, 8, DeadlyOutcomes::lightningExecution));
		OutcomeRegistry.register(new LuckyOutcome("deadly_magma_drop_cage", "Floor-Is-Lava Cage", OutcomeTier.DEADLY, 8, DeadlyOutcomes::magmaCage));
		OutcomeRegistry.register(new LuckyOutcome("deadly_void_shatter", "Abyss Shatter Pit", OutcomeTier.DEADLY, 6, DeadlyOutcomes::abyssPit));
	}

	private static void buildCage(ServerLevel level, BlockPos center, Block wallBlock, Block barBlock, int ttl) {
		for (int dx = -2; dx <= 2; dx++) {
			for (int dy = -1; dy <= 4; dy++) {
				for (int dz = -2; dz <= 2; dz++) {
					boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
					boolean floor = dy == -1;
					boolean roof = dy == 4;
					BlockPos bp = center.offset(dx, dy, dz);
					if (floor || roof) {
						TickBudgetedBlockQueue.enqueueTemporary(level, bp, wallBlock.defaultBlockState(), ttl, false);
					} else if (edge) {
						boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
						Block chosen = corner ? wallBlock : barBlock;
						TickBudgetedBlockQueue.enqueueTemporary(level, bp, chosen.defaultBlockState(), ttl, false);
					}
				}
			}
		}
	}

	private static void anvilRain(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = player.position();
		TelegraphScheduler.telegraphTrap(
			level, player, c,
			Component.literal("⚠ LOOK UP! ⚠").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
			Component.literal("Anvil Ceiling Incoming!").withStyle(ChatFormatting.GOLD),
			SoundEvents.RAID_HORN.value(), 1.35f, ParticleTypes.CRIT, 24,
			() -> {
				BlockPos center = player.blockPosition();
				for (int dx = -2; dx <= 2; dx++) {
					for (int dz = -2; dz <= 2; dz++) {
						if (Math.abs(dx) + Math.abs(dz) > 3) continue;
						BlockPos spawn = center.offset(dx, 9 + ((Math.abs(dx) + Math.abs(dz)) % 2), dz);
						if (!level.isLoaded(spawn)) continue;
						FallingBlockEntity anvil = FallingBlockEntity.fall(level, spawn, Blocks.ANVIL.defaultBlockState());
						anvil.setHurtsEntities(6.0f, 36);
					}
				}
				ChaosUtil.playSound(level, player.position(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.1f, 0.7f);
			}
		);
	}

	private static void obsidianLavaCage(ServerLevel level, ServerPlayer player, BlockPos pos) {
		BlockPos locked = player.blockPosition();
		Vec3 c = Vec3.atCenterOf(locked);
		int ttl = ChaosLuckyConfig.get().temporaryBlockTtlTicks;
		TelegraphScheduler.telegraphTrap(
			level, player, c,
			Component.literal("⚠ TRAPPED! ⚠").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
			Component.literal("Obsidian Cage + Rising Lava!").withStyle(ChatFormatting.GOLD),
			SoundEvents.BELL_RESONATE, 0.6f, ParticleTypes.FLAME, 20,
			() -> {
				buildCage(level, locked, Blocks.OBSIDIAN, Blocks.IRON_BARS, ttl);
				TelegraphScheduler.schedule(level, 18, player.getUUID(), () -> {
					TickBudgetedBlockQueue.enqueueTemporary(level, locked.above(3), Blocks.LAVA.defaultBlockState(), Math.max(80, ttl - 20), true);
					ChaosUtil.playSound(level, c, SoundEvents.FLINTANDSTEEL_USE, SoundSource.HOSTILE, 1.2f, 0.6f);
				});
			}
		);
	}

	private static void ironTntCage(ServerLevel level, ServerPlayer player, BlockPos pos) {
		BlockPos locked = player.blockPosition();
		Vec3 c = Vec3.atCenterOf(locked);
		int ttl = ChaosLuckyConfig.get().temporaryBlockTtlTicks;
		TelegraphScheduler.telegraphTrap(
			level, player, c,
			Component.literal("⚠ BOOM CAGE! ⚠").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
			Component.literal("Iron Trap Incoming!").withStyle(ChatFormatting.YELLOW),
			SoundEvents.TNT_PRIMED, 0.85f, ParticleTypes.LARGE_SMOKE, 20,
			() -> {
				buildCage(level, locked, Blocks.IRON_BLOCK, Blocks.IRON_BARS, ttl);
				for (int i = 0; i < 3; i++) {
					PrimedTnt tnt = new PrimedTnt(level, c.x + (i - 1) * 0.6, locked.getY() + 3.0, c.z, null);
					tnt.setFuse(38 + i * 6);
					level.addFreshEntity(tnt);
				}
			}
		);
	}

	private static void chargedCreepers(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = player.position();
		TelegraphScheduler.telegraphTrap(
			level, player, c,
			Component.literal("⚠ CHARGED! ⚠").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
			Component.literal("Supercharged Creeper Ambush!").withStyle(ChatFormatting.RED),
			SoundEvents.CREEPER_PRIMED, 0.7f, ParticleTypes.SOUL_FIRE_FLAME, 24,
			() -> {
				Vec3 p = player.position();
				int count = Math.min(3, ChaosLuckyConfig.get().maxMobsPerOutcome);
				LightningBolt visual = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
				if (visual != null) {
					visual.setVisualOnly(true);
				}
				for (int i = 0; i < count; i++) {
					Creeper creeper = EntityTypes.CREEPER.create(level, EntitySpawnReason.EVENT);
					if (creeper == null) continue;
					double a = (Math.PI * 2.0 * i) / count;
					creeper.setPos(p.x + Math.cos(a) * 3.4, p.y + 0.5, p.z + Math.sin(a) * 3.4);
					level.addFreshEntity(creeper);
					if (visual != null) {
						creeper.thunderHit(level, visual);
					}
					creeper.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1));
				}
				ChaosUtil.playSound(level, p, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 0.9f, 1.3f);
			}
		);
	}

	private static void pitTrap(ServerLevel level, ServerPlayer player, BlockPos pos) {
		BlockPos start = player.blockPosition();
		Vec3 c = Vec3.atCenterOf(start);
		TelegraphScheduler.telegraphTrap(
			level, player, c,
			Component.literal("⚠ WATCH YOUR STEP! ⚠").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
			Component.literal("The Floor Is Vanishing!").withStyle(ChatFormatting.GOLD),
			SoundEvents.ANVIL_LAND, 0.55f, ParticleTypes.CLOUD, 20,
			() -> {
				int depth = 11;
				for (int dx = -1; dx <= 1; dx++) {
					for (int dz = -1; dz <= 1; dz++) {
						for (int dy = -1; dy >= -depth; dy--) {
							BlockPos bp = start.offset(dx, dy, dz);
							if (dy == -depth) {
								TickBudgetedBlockQueue.enqueue(level, bp, Blocks.LAVA.defaultBlockState(), Block.UPDATE_CLIENTS);
							} else {
								TickBudgetedBlockQueue.enqueue(level, bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
							}
						}
					}
				}
			}
		);
	}

	private static void tntSpiral(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = player.position();
		TelegraphScheduler.telegraphTrap(
			level, player, c,
			Component.literal("⚠ RUN! ⚠").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
			Component.literal("TNT Spiral Activated!").withStyle(ChatFormatting.YELLOW),
			SoundEvents.TNT_PRIMED, 0.95f, ParticleTypes.FLAME, 20,
			() -> {
				Vec3 p = player.position();
				for (int i = 0; i < 8; i++) {
					final int idx = i;
					TelegraphScheduler.schedule(level, i * 4 + 1, () -> {
						double angle = idx * 0.95;
						double r = 1.6 + idx * 0.35;
						PrimedTnt tnt = new PrimedTnt(level, p.x + Math.cos(angle) * r, p.y + 1.0 + idx * 0.45, p.z + Math.sin(angle) * r, null);
						tnt.setFuse(32 + idx * 2);
						level.addFreshEntity(tnt);
					});
				}
			}
		);
	}

	private static void arrowVolleyDome(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = player.position();
		TelegraphScheduler.telegraphTrap(
			level, player, c,
			Component.literal("⚠ ARROWS! ⚠").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
			Component.literal("Take Cover!").withStyle(ChatFormatting.GOLD),
			SoundEvents.CROSSBOW_LOADING_END.value(), 0.7f, ParticleTypes.CRIT, 24,
			() -> {
				Vec3 target = player.position().add(0, 1.0, 0);
				for (int i = 0; i < 16; i++) {
					double a = (Math.PI * 2.0 * i) / 16.0;
					double sx = target.x + Math.cos(a) * 5.5;
					double sy = target.y + 6.5;
					double sz = target.z + Math.sin(a) * 5.5;
					Arrow arrow = new Arrow(level, sx, sy, sz, new ItemStack(Items.ARROW), null);
					Vec3 dir = target.subtract(sx, sy, sz).normalize().scale(2.1);
					arrow.setDeltaMovement(dir);
					arrow.setBaseDamage(3.8);
					arrow.igniteForSeconds(4);
					arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
					level.addFreshEntity(arrow);
				}
				ChaosUtil.playSound(level, target, SoundEvents.ARROW_SHOOT, SoundSource.HOSTILE, 1.3f, 0.85f);
			}
		);
	}

	private static void lightningExecution(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = player.position();
		TelegraphScheduler.telegraphTrap(
			level, player, c,
			Component.literal("⚠ SMITE! ⚠").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
			Component.literal("Lightning Lock-On!").withStyle(ChatFormatting.RED),
			SoundEvents.BELL_RESONATE, 1.2f, ParticleTypes.END_ROD, 22,
			() -> {
				for (int i = 0; i < 3; i++) {
					TelegraphScheduler.schedule(level, i * 6 + 1, player.getUUID(), () -> {
						Vec3 p = player.position();
						LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
						if (bolt != null) {
							bolt.setPos(p.x, p.y, p.z);
							bolt.setVisualOnly(true);
							level.addFreshEntity(bolt);
						}
						player.hurtServer(level, level.damageSources().lightningBolt(), 5.5f);
					});
				}
			}
		);
	}

	private static void magmaCage(ServerLevel level, ServerPlayer player, BlockPos pos) {
		BlockPos locked = player.blockPosition();
		Vec3 c = Vec3.atCenterOf(locked);
		int ttl = ChaosLuckyConfig.get().temporaryBlockTtlTicks;
		TelegraphScheduler.telegraphTrap(
			level, player, c,
			Component.literal("⚠ FLOOR IS LAVA! ⚠").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
			Component.literal("Magma Chamber Sealed!").withStyle(ChatFormatting.RED),
			SoundEvents.BLAZE_SHOOT.value(), 0.6f, ParticleTypes.FLAME, 20,
			() -> {
				buildCage(level, locked, Blocks.MAGMA_BLOCK, Blocks.IRON_BARS, ttl);
				player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 1));
				player.igniteForSeconds(4);
			}
		);
	}

	private static void abyssPit(ServerLevel level, ServerPlayer player, BlockPos pos) {
		BlockPos start = player.blockPosition();
		Vec3 c = Vec3.atCenterOf(start);
		TelegraphScheduler.telegraphTrap(
			level, player, c,
			Component.literal("⚠ ABYSS! ⚠").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD),
			Component.literal("Brace For Impact!").withStyle(ChatFormatting.RED),
			SoundEvents.WARDEN_ROAR, 0.75f, ParticleTypes.PORTAL, 30,
			() -> {
				player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0));
				for (int dx = -2; dx <= 2; dx++) {
					for (int dz = -2; dz <= 2; dz++) {
						if (dx * dx + dz * dz > 5) continue;
						for (int dy = -1; dy >= -14; dy--) {
							BlockPos bp = start.offset(dx, dy, dz);
							if (dy == -14) {
								TickBudgetedBlockQueue.enqueue(level, bp, Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
							} else if (dy == -13) {
								TickBudgetedBlockQueue.enqueue(level, bp, Blocks.POINTED_DRIPSTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
							} else {
								TickBudgetedBlockQueue.enqueue(level, bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
							}
						}
					}
				}
				Vec3 pull = c.subtract(player.position());
				if (pull.horizontalDistanceSqr() > 0.05) {
					ChaosUtil.setVelocity(player, new Vec3(pull.x * 0.4, -0.35, pull.z * 0.4));
				}
			}
		);
	}
}
