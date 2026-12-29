package com.chaoslucky.boss;

import com.chaoslucky.config.ChaosLuckyConfig;
import com.chaoslucky.registry.ModItems;
import com.chaoslucky.util.ChaosUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages custom named bosses (Chaos Warden Knight mini-boss & Avatar of Chaos Finale Boss)
 * with ServerBossEvent bars, periodic special attacks, cleanup, and guaranteed drops.
 */
public final class ChaosBossManager {
	private static final class ActiveBoss {
		final UUID bossUuid;
		final UUID ownerUuid;
		final ServerBossEvent bar;
		final boolean finale;
		int ageTicks;

		ActiveBoss(UUID bossUuid, UUID ownerUuid, ServerBossEvent bar, boolean finale) {
			this.bossUuid = bossUuid;
			this.ownerUuid = ownerUuid;
			this.bar = bar;
			this.finale = finale;
		}
	}

	private static final Map<UUID, ActiveBoss> BOSSES = new ConcurrentHashMap<>();

	private ChaosBossManager() {}

	public static void spawnMiniBoss(ServerLevel level, ServerPlayer target, Vec3 pos) {
		WitherSkeleton boss = EntityType.WITHER_SKELETON.create(level, EntitySpawnReason.EVENT);
		if (boss == null) return;
		boss.setPos(pos.x, pos.y, pos.z);
		boss.setCustomName(Component.literal("Chaos Warden Knight").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
		boss.setCustomNameVisible(true);
		boss.setPersistenceRequired();
		var hp = boss.getAttribute(Attributes.MAX_HEALTH);
		if (hp != null) hp.setBaseValue(120.0);
		boss.setHealth(120.0f);
		var kb = boss.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
		if (kb != null) kb.setBaseValue(0.65);
		var atk = boss.getAttribute(Attributes.ATTACK_DAMAGE);
		if (atk != null) atk.setBaseValue(8.0);
		boss.setItemSlot(EquipmentSlot.HEAD, ChaosUtil.enchant(level.registryAccess(), new ItemStack(Items.NETHERITE_HELMET), Enchantments.PROTECTION, 3));
		boss.setItemSlot(EquipmentSlot.CHEST, ChaosUtil.enchant(level.registryAccess(), new ItemStack(Items.DIAMOND_CHESTPLATE), Enchantments.PROTECTION, 3));
		boss.setItemSlot(EquipmentSlot.MAINHAND, ChaosUtil.enchant(level.registryAccess(), new ItemStack(Items.NETHERITE_SWORD), Enchantments.SHARPNESS, 3));
		boss.setDropChance(EquipmentSlot.MAINHAND, 0.0f);
		boss.setDropChance(EquipmentSlot.HEAD, 0.0f);
		boss.setDropChance(EquipmentSlot.CHEST, 0.0f);
		boss.setTarget(target);
		level.addFreshEntity(boss);

		ServerBossEvent bar = new ServerBossEvent(
			UUID.randomUUID(),
			Component.literal("⚔ Chaos Warden Knight ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
			BossEvent.BossBarColor.RED,
			BossEvent.BossBarOverlay.NOTCHED_10
		);
		bar.addPlayer(target);
		BOSSES.put(boss.getUUID(), new ActiveBoss(boss.getUUID(), target.getUUID(), bar, false));

		ChaosUtil.playSound(level, pos, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.9f, 0.95f);
		level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 1.0, pos.z, 32, 0.9, 1.0, 0.9, 0.1);
	}

	public static void triggerFinaleEvent(ServerLevel level, ServerPlayer player) {
		String mode = ChaosLuckyConfig.get().finaleMode;
		Vec3 p = player.position();
		ChaosUtil.sendTitle(
			player,
			Component.literal("★ LUCKY FINALE ★").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
			Component.literal(mode.equals("beam") ? "Blade of Chaos Bestowed!" : "Defeat the Avatar of Chaos!").withStyle(ChatFormatting.GOLD),
			6, 55, 16
		);
		ChaosUtil.playSound(level, p, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.MASTER, 1.2f, 0.8f);
		ChaosUtil.playSound(level, p, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 0.9f);
		// Celebratory beam pillar
		for (int y = 0; y < 14; y++) {
			level.sendParticles(ParticleTypes.END_ROD, p.x, p.y + y * 0.9, p.z, 3, 0.25, 0.1, 0.25, 0.02);
		}

		if (mode.equals("beam") || mode.equals("both")) {
			ChaosUtil.giveOrDrop(player, new ItemStack(ModItems.BLADE_OF_CHAOS.get()));
			ChaosUtil.spawnDrop(level, p.add(0, 1.2, 0), new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 3), new Vec3(0, 0.35, 0));
			ChaosUtil.spawnDrop(level, p.add(0, 1.2, 0), new ItemStack(ModItems.CHAOS_TOTEM.get()), new Vec3(0.08, 0.38, -0.08));
		}
		if (mode.equals("boss") || mode.equals("both")) {
			spawnFinaleBoss(level, player, p.add(player.getLookAngle().scale(6.0)).add(0, 1.0, 0));
		}
	}

	private static void spawnFinaleBoss(ServerLevel level, ServerPlayer target, Vec3 pos) {
		WitherSkeleton boss = EntityType.WITHER_SKELETON.create(level, EntitySpawnReason.EVENT);
		if (boss == null) {
			// Safety guarantee: always deliver the Blade of Chaos even if entity creation fails
			ChaosUtil.giveOrDrop(target, new ItemStack(ModItems.BLADE_OF_CHAOS.get()));
			return;
		}
		boss.setPos(pos.x, pos.y, pos.z);
		boss.setCustomName(Component.literal("Avatar of Chaos").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
		boss.setCustomNameVisible(true);
		boss.setPersistenceRequired();
		var hp = boss.getAttribute(Attributes.MAX_HEALTH);
		if (hp != null) hp.setBaseValue(180.0);
		boss.setHealth(180.0f);
		var spd = boss.getAttribute(Attributes.MOVEMENT_SPEED);
		if (spd != null) spd.setBaseValue(0.32);
		var kb = boss.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
		if (kb != null) kb.setBaseValue(0.8);
		var atk = boss.getAttribute(Attributes.ATTACK_DAMAGE);
		if (atk != null) atk.setBaseValue(10.0);

		boss.setItemSlot(EquipmentSlot.HEAD, ChaosUtil.enchant(level.registryAccess(), new ItemStack(Items.NETHERITE_HELMET), Enchantments.PROTECTION, 4));
		boss.setItemSlot(EquipmentSlot.CHEST, ChaosUtil.enchant(level.registryAccess(), new ItemStack(Items.NETHERITE_CHESTPLATE), Enchantments.PROTECTION, 4));
		boss.setItemSlot(EquipmentSlot.LEGS, ChaosUtil.enchant(level.registryAccess(), new ItemStack(Items.NETHERITE_LEGGINGS), Enchantments.PROTECTION, 4));
		boss.setItemSlot(EquipmentSlot.FEET, ChaosUtil.enchant(level.registryAccess(), new ItemStack(Items.NETHERITE_BOOTS), Enchantments.PROTECTION, 4));
		boss.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.BLADE_OF_CHAOS.get()));
		boss.setDropChance(EquipmentSlot.HEAD, 0.0f);
		boss.setDropChance(EquipmentSlot.CHEST, 0.0f);
		boss.setDropChance(EquipmentSlot.LEGS, 0.0f);
		boss.setDropChance(EquipmentSlot.FEET, 0.0f);
		boss.setDropChance(EquipmentSlot.MAINHAND, 0.0f);
		boss.addEffect(new MobEffectInstance(MobEffects.GLOWING, 6000, 0));
		boss.setTarget(target);
		level.addFreshEntity(boss);

		ServerBossEvent bar = new ServerBossEvent(
			UUID.randomUUID(),
			Component.literal("★ AVATAR OF CHAOS ★").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
			BossEvent.BossBarColor.PURPLE,
			BossEvent.BossBarOverlay.NOTCHED_12
		);
		bar.setDarkenScreen(true);
		bar.addPlayer(target);
		BOSSES.put(boss.getUUID(), new ActiveBoss(boss.getUUID(), target.getUUID(), bar, true));
		ChaosUtil.playSound(level, pos, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.3f, 0.72f);
	}

	public static void tickServer(MinecraftServer server) {
		if (BOSSES.isEmpty()) return;
		Iterator<Map.Entry<UUID, ActiveBoss>> it = BOSSES.entrySet().iterator();
		while (it.hasNext()) {
			ActiveBoss active = it.next().getValue();
			active.ageTicks++;
			LivingEntity bossEntity = findBossEntity(server, active.bossUuid);
			if (bossEntity == null || !bossEntity.isAlive()) {
				// If finale boss despawned/fell in void before dying normally, still guarantee Blade of Chaos to owner
				ServerPlayer owner = server.getPlayerList().getPlayer(active.ownerUuid);
				if (active.finale && owner != null && !hasBlade(owner)) {
					ChaosUtil.giveOrDrop(owner, new ItemStack(ModItems.BLADE_OF_CHAOS.get()));
					owner.sendSystemMessage(Component.literal("The Avatar vanished — Blade of Chaos claimed!").withStyle(ChatFormatting.LIGHT_PURPLE));
				}
				active.bar.removeAllPlayers();
				it.remove();
				continue;
			}

			active.bar.setProgress(Math.clamp(bossEntity.getHealth() / bossEntity.getMaxHealth(), 0.0f, 1.0f));
			ServerLevel level = (ServerLevel) bossEntity.level();
			ServerPlayer owner = server.getPlayerList().getPlayer(active.ownerUuid);
			if (owner != null && owner.distanceToSqr(bossEntity) < 4096.0) {
				active.bar.addPlayer(owner);
			}

			// Special attacks every 5 seconds (100 ticks)
			if (active.ageTicks % 100 == 0 && owner != null && owner.level() == level && owner.distanceToSqr(bossEntity) < 576.0) {
				int attack = (active.ageTicks / 100) % 3;
				if (attack == 0) {
					// Shockwave leap
					Vec3 toOwner = owner.position().subtract(bossEntity.position());
					Vec3 horiz = toOwner.horizontalDistanceSqr() > 0.01 ? new Vec3(toOwner.x, 0, toOwner.z).normalize() : new Vec3(1, 0, 0);
					ChaosUtil.setVelocity(bossEntity, horiz.scale(0.95).add(0, 0.52, 0));
					level.sendParticles(ParticleTypes.EXPLOSION, bossEntity.getX(), bossEntity.getY() + 0.5, bossEntity.getZ(), 2, 0.5, 0.3, 0.5, 0.0);
					ChaosUtil.playSound(level, bossEntity.position(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.85f, 0.85f);
					for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(bossEntity.position(), 8.0, 4.0, 8.0), t -> t != bossEntity)) {
						ChaosUtil.addVelocity(e, new Vec3(0, 0.45, 0));
					}
				} else if (attack == 1) {
					// Visual lightning strike cue at owner's spot
					LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
					if (bolt != null) {
						bolt.setPos(owner.getX(), owner.getY(), owner.getZ());
						bolt.setVisualOnly(true);
						level.addFreshEntity(bolt);
					}
					owner.hurtServer(level, level.damageSources().lightningBolt(), active.finale ? 4.5f : 3.0f);
				} else if (active.finale) {
					// Summon max 2 small zombie minions
					for (int i = 0; i < 2; i++) {
						Zombie minion = EntityType.ZOMBIE.create(level, EntitySpawnReason.EVENT);
						if (minion != null) {
							minion.setPos(bossEntity.getX() + (i == 0 ? 2 : -2), bossEntity.getY(), bossEntity.getZ());
							minion.setCustomName(Component.literal("Chaos Minion").withStyle(ChatFormatting.RED));
							minion.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
							minion.setTarget(owner);
							level.addFreshEntity(minion);
						}
					}
				}
			}
		}
	}

	public static void onEntityDeath(LivingEntity dead, Entity killer) {
		ActiveBoss active = BOSSES.remove(dead.getUUID());
		if (active == null) return;
		active.bar.removeAllPlayers();
		if (!(dead.level() instanceof ServerLevel level)) return;
		Vec3 p = dead.position();
		level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.x, p.y + 1.0, p.z, 40, 0.8, 0.9, 0.8, 0.3);
		ChaosUtil.playSound(level, p, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.3f, 0.85f);

		if (active.finale) {
			if (killer instanceof ServerPlayer sp) {
				ChaosUtil.giveOrDrop(sp, new ItemStack(ModItems.BLADE_OF_CHAOS.get()));
				ChaosUtil.sendTitle(
					sp,
					Component.literal("VICTORY!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
					Component.literal("You claimed the Blade of Chaos!").withStyle(ChatFormatting.LIGHT_PURPLE),
					4, 50, 14
				);
			} else {
				ChaosUtil.spawnDrop(level, p.add(0, 0.5, 0), new ItemStack(ModItems.BLADE_OF_CHAOS.get()), new Vec3(0, 0.3, 0));
			}
			ChaosUtil.spawnDrop(level, p.add(0, 0.6, 0), new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 3), new Vec3(0.08, 0.3, 0));
			ChaosUtil.spawnDrop(level, p.add(0, 0.6, 0), new ItemStack(ModItems.CHAOS_TOTEM.get()), new Vec3(-0.08, 0.3, 0.08));
		} else {
			ChaosUtil.spawnDrop(level, p.add(0, 0.5, 0), new ItemStack(Items.DIAMOND, 8), new Vec3(0, 0.3, 0));
			ChaosUtil.spawnDrop(level, p.add(0, 0.5, 0), new ItemStack(ModItems.ENERGY_CELL.get(), 6), new Vec3(0.08, 0.32, 0));
			ChaosUtil.spawnDrop(level, p.add(0, 0.5, 0), new ItemStack(ModItems.COMBAT_STIM.get(), 3), new Vec3(-0.08, 0.32, 0));
		}
	}

	private static boolean hasBlade(ServerPlayer player) {
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			if (player.getInventory().getItem(i).is(ModItems.BLADE_OF_CHAOS.get())) return true;
		}
		return false;
	}

	private static LivingEntity findBossEntity(MinecraftServer server, UUID uuid) {
		for (ServerLevel lvl : server.getAllLevels()) {
			Entity e = lvl.getEntity(uuid);
			if (e instanceof LivingEntity le) return le;
		}
		return null;
	}

	public static void clearAll() {
		for (ActiveBoss b : BOSSES.values()) {
			b.bar.removeAllPlayers();
		}
		BOSSES.clear();
	}
}
