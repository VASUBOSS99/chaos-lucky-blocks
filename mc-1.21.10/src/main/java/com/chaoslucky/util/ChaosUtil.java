package com.chaoslucky.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

public final class ChaosUtil {
	private ChaosUtil() {}

	public static void playSound(ServerLevel level, Vec3 pos, SoundEvent sound, SoundSource source, float volume, float pitch) {
		level.playSound(null, pos.x, pos.y, pos.z, sound, source, volume, pitch);
	}

	public static void playSound(ServerLevel level, Vec3 pos, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch) {
		level.playSound(null, pos.x, pos.y, pos.z, sound.value(), source, volume, pitch);
	}

	public static void playSound(ServerLevel level, BlockPos pos, SoundEvent sound, SoundSource source, float volume, float pitch) {
		level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, source, volume, pitch);
	}

	public static void sendActionBar(ServerPlayer player, Component message) {
		player.displayClientMessage(message, true);
	}

	public static void sendTitle(ServerPlayer player, Component title, Component subtitle, int fadeIn, int stay, int fadeOut) {
		if (player.connection == null) return;
		player.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
		if (subtitle != null) {
			player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
		}
		if (title != null) {
			player.connection.send(new ClientboundSetTitleTextPacket(title));
		}
	}

	public static void giveOrDrop(ServerPlayer player, ItemStack stack) {
		if (stack.isEmpty()) return;
		if (!player.getInventory().add(stack)) {
			ItemEntity drop = new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), stack);
			drop.setDefaultPickUpDelay();
			player.level().addFreshEntity(drop);
		}
	}

	public static ItemEntity spawnDrop(ServerLevel level, Vec3 pos, ItemStack stack, Vec3 velocity) {
		ItemEntity drop = new ItemEntity(level, pos.x, pos.y, pos.z, stack);
		drop.setDeltaMovement(velocity);
		drop.setDefaultPickUpDelay();
		level.addFreshEntity(drop);
		return drop;
	}

	public static <T extends Entity> Optional<T> spawnEntity(ServerLevel level, EntityType<T> type, Vec3 pos) {
		BlockPos bp = BlockPos.containing(pos);
		if (!level.isLoaded(bp)) return Optional.empty();
		T entity = type.create(level, EntitySpawnReason.EVENT);
		if (entity == null) return Optional.empty();
		entity.setPos(pos.x, pos.y, pos.z);
		level.addFreshEntity(entity);
		return Optional.of(entity);
	}

	public static ItemStack enchant(RegistryAccess registries, ItemStack stack, ResourceKey<Enchantment> key, int level) {
		registries.lookup(Registries.ENCHANTMENT)
			.flatMap(lookup -> lookup.get(key))
			.ifPresent(holder -> {
				ItemEnchantments current = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
				ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(current);
				mutable.set(holder, level);
				stack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
			});
		return stack;
	}

	public static void setDisplayName(ItemStack stack, Component name) {
		stack.set(DataComponents.CUSTOM_NAME, name);
	}

	public static void setVelocity(Entity entity, Vec3 velocity) {
		entity.setDeltaMovement(velocity);
		entity.hurtMarked = true;
		if (entity instanceof ServerPlayer sp && sp.connection != null) {
			sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
		}
	}

	public static void addVelocity(Entity entity, Vec3 delta) {
		setVelocity(entity, entity.getDeltaMovement().add(delta));
	}
}
