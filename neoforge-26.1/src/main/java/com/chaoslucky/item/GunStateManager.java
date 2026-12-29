package com.chaoslucky.item;

import com.chaoslucky.config.ChaosLuckyConfig;
import com.chaoslucky.registry.ModItems;
import com.chaoslucky.util.ChaosUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Authoritative server-side rate limiter, reload tracker, and jetpack fuel manager.
 * Cleaned up automatically on disconnect.
 */
public final class GunStateManager {
	public record ReloadTask(long finishTick, int slot, String gunId) {}

	private static final int MAX_JETPACK_FUEL = 40;
	private static final Map<UUID, Long> LAST_FIRE_TICK = new ConcurrentHashMap<>();
	private static final Map<UUID, ReloadTask> ACTIVE_RELOADS = new ConcurrentHashMap<>();
	private static final Map<UUID, Integer> JETPACK_FUEL = new ConcurrentHashMap<>();
	private static final Map<UUID, Long> LAST_JETPACK_TICK = new ConcurrentHashMap<>();
	private static final Map<UUID, Long> FALL_PROTECT_UNTIL = new ConcurrentHashMap<>();

	private GunStateManager() {}

	public static boolean canFire(ServerPlayer player, GunSpec spec) {
		long now = player.level().getGameTime();
		if (ACTIVE_RELOADS.containsKey(player.getUUID())) {
			return false;
		}
		long last = LAST_FIRE_TICK.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2);
		if (now - last < spec.fireCooldownTicks()) {
			return false;
		}
		LAST_FIRE_TICK.put(player.getUUID(), now);
		return true;
	}

	public static void protectFromFall(ServerPlayer player, int ticks) {
		FALL_PROTECT_UNTIL.put(player.getUUID(), player.level().getGameTime() + ticks);
		player.resetFallDistance();
	}

	public static boolean isFallProtected(ServerPlayer player) {
		Long until = FALL_PROTECT_UNTIL.get(player.getUUID());
		return until != null && player.level().getGameTime() <= until;
	}

	public static int getAmmo(ItemStack stack, GunSpec spec) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null) {
			return spec.magSize();
		}
		CompoundTag tag = data.copyTag();
		return tag.contains("chaos_ammo") ? tag.getIntOr("chaos_ammo", spec.magSize()) : spec.magSize();
	}

	public static void setAmmo(ItemStack stack, int ammo) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt("chaos_ammo", Math.max(0, ammo)));
	}

	public static void startReload(ServerPlayer player, ItemStack stack, GunItem gun) {
		GunSpec spec = gun.spec();
		UUID id = player.getUUID();
		if (ACTIVE_RELOADS.containsKey(id)) return;

		int current = getAmmo(stack, spec);
		if (current >= spec.magSize()) {
			ChaosUtil.sendActionBar(player, Component.literal(spec.magSize() + " / " + spec.magSize() + " FULL").withStyle(ChatFormatting.GREEN));
			return;
		}

		boolean hasAmmo = player.isCreative() || spec.energyRecharge() || countItem(player, spec.ammoItem().get()) > 0;
		if (!hasAmmo) {
			ChaosUtil.playSound(player.level(), player.position(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.8f, 1.4f);
			ChaosUtil.sendActionBar(player, Component.literal("NO AMMO (" + spec.ammoName() + ")").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
			return;
		}

		long finish = player.level().getGameTime() + spec.reloadTicks();
		ACTIVE_RELOADS.put(id, new ReloadTask(finish, player.getInventory().getSelectedSlot(), spec.id()));
		ChaosUtil.playSound(player.level(), player.position(), SoundEvents.CROSSBOW_LOADING_START, SoundSource.PLAYERS, 0.9f, 1.15f);
		ChaosUtil.sendActionBar(player, Component.literal("RELOADING...").withStyle(ChatFormatting.YELLOW));
	}

	public static void handleJetpackThrust(ServerPlayer player) {
		ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
		if (!boots.is(ModItems.JUMP_BOOTS.get())) return;

		UUID id = player.getUUID();
		long now = player.level().getGameTime();
		long last = LAST_JETPACK_TICK.getOrDefault(id, Long.MIN_VALUE / 2);
		if (now - last < 1) return;

		int fuel = JETPACK_FUEL.getOrDefault(id, MAX_JETPACK_FUEL);
		if (fuel <= 0) {
			if (now - last >= 10) {
				ChaosUtil.sendActionBar(player, Component.literal("Jetpack Fuel: EMPTY").withStyle(ChatFormatting.RED));
				LAST_JETPACK_TICK.put(id, now);
			}
			return;
		}

		fuel = Math.max(0, fuel - 2);
		JETPACK_FUEL.put(id, fuel);
		LAST_JETPACK_TICK.put(id, now);
		protectFromFall(player, 40);

		var v = player.getDeltaMovement();
		double nextY = Math.min(0.62, Math.max(0.28, v.y + 0.24));
		ChaosUtil.setVelocity(player, new net.minecraft.world.phys.Vec3(v.x * 1.03, nextY, v.z * 1.03));

		ServerLevel level = player.level();
		level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, player.getX(), player.getY() + 0.1, player.getZ(), 3, 0.18, 0.05, 0.18, 0.02);
		level.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, player.getX(), player.getY() + 0.05, player.getZ(), 2, 0.16, 0.05, 0.16, 0.01);
		if (now % 4 == 0) {
			ChaosUtil.playSound(level, player.position(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.35f, 1.5f);
		}
		int pct = (fuel * 100) / MAX_JETPACK_FUEL;
		ChaosUtil.sendActionBar(player, Component.literal("Jetpack Fuel: " + pct + "%").withStyle(pct > 30 ? ChatFormatting.AQUA : ChatFormatting.GOLD));
	}

	public static void tickServer(MinecraftServer server) {
		long now = server.overworld().getGameTime();

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			UUID id = player.getUUID();

			if (player.onGround()) {
				int fuel = JETPACK_FUEL.getOrDefault(id, MAX_JETPACK_FUEL);
				if (fuel < MAX_JETPACK_FUEL) {
					JETPACK_FUEL.put(id, Math.min(MAX_JETPACK_FUEL, fuel + 2));
				}
			}

			// Passive energy recharge for Plasma Rifle & Freeze Ray when not full
			if (now % 10 == 0) {
				ItemStack held = player.getMainHandItem();
				if (held.getItem() instanceof GunItem gun && gun.spec().energyRecharge() && !ACTIVE_RELOADS.containsKey(id)) {
					int ammo = getAmmo(held, gun.spec());
					if (ammo < gun.spec().magSize()) {
						setAmmo(held, ammo + 1);
					}
				}
			}

			// Fall damage immunity window after grapple/jetpack
			if (isFallProtected(player)) {
				player.resetFallDistance();
			}
		}

		// Finish completed reloads
		Iterator<Map.Entry<UUID, ReloadTask>> it = ACTIVE_RELOADS.entrySet().iterator();
		while (it.hasNext()) {
			var entry = it.next();
			UUID id = entry.getKey();
			ReloadTask task = entry.getValue();
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player == null) {
				it.remove();
				continue;
			}
			if (player.level().getGameTime() < task.finishTick()) {
				continue;
			}
			it.remove();
			ItemStack stack = player.getInventory().getItem(task.slot());
			if (!(stack.getItem() instanceof GunItem gun) || !gun.spec().id().equals(task.gunId())) {
				continue;
			}
			GunSpec spec = gun.spec();
			int current = getAmmo(stack, spec);
			int needed = spec.magSize() - current;
			if (needed <= 0) continue;

			if (player.isCreative()) {
				setAmmo(stack, spec.magSize());
			} else if (spec.energyRecharge()) {
				int cells = consumeItem(player, spec.ammoItem().get(), 1);
				setAmmo(stack, cells > 0 ? spec.magSize() : Math.min(spec.magSize(), current + spec.magSize() / 2));
			} else {
				int taken = consumeItem(player, spec.ammoItem().get(), needed);
				setAmmo(stack, current + taken);
			}
			int updated = getAmmo(stack, spec);
			ChaosUtil.playSound(player.level(), player.position(), SoundEvents.CROSSBOW_LOADING_END, SoundSource.PLAYERS, 1.0f, 1.1f);
			ChaosUtil.sendActionBar(player, Component.literal(updated + " / " + spec.magSize()).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
		}

		// Enforce config sanity limit unused cleanup
		if (now % 400 == 0 && FALL_PROTECT_UNTIL.size() > 64) {
			FALL_PROTECT_UNTIL.entrySet().removeIf(e -> server.getPlayerList().getPlayer(e.getKey()) == null);
		}
		if (ChaosLuckyConfig.get() == null) {
			ChaosLuckyConfig.load();
		}
	}

	public static int countItem(ServerPlayer player, Item item) {
		int total = 0;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack st = player.getInventory().getItem(i);
			if (st.is(item)) total += st.getCount();
		}
		return total;
	}

	public static int consumeItem(ServerPlayer player, Item item, int maxCount) {
		int remaining = maxCount;
		for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
			ItemStack st = player.getInventory().getItem(i);
			if (st.is(item)) {
				int take = Math.min(remaining, st.getCount());
				st.shrink(take);
				remaining -= take;
			}
		}
		return maxCount - remaining;
	}

	public static void clearPlayer(UUID id) {
		LAST_FIRE_TICK.remove(id);
		ACTIVE_RELOADS.remove(id);
		JETPACK_FUEL.remove(id);
		LAST_JETPACK_TICK.remove(id);
		FALL_PROTECT_UNTIL.remove(id);
	}
}
