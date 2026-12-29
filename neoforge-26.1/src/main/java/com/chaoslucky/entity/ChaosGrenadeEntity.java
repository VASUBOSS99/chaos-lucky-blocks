package com.chaoslucky.entity;

import com.chaoslucky.config.ChaosLuckyConfig;
import com.chaoslucky.item.GrenadeType;
import com.chaoslucky.registry.ModEntities;
import com.chaoslucky.registry.ModItems;
import com.chaoslucky.util.ChaosUtil;
import com.chaoslucky.util.TelegraphScheduler;
import com.chaoslucky.util.TickBudgetedBlockQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ChaosGrenadeEntity extends ThrowableItemProjectile {
	private GrenadeType grenadeType = GrenadeType.CLUSTER;
	private int ageTicks = 0;
	private int bouncesLeft = 3;
	private boolean isSubMunition = false;

	public ChaosGrenadeEntity(EntityType<? extends ChaosGrenadeEntity> type, Level level) {
		super(type, level);
	}

	public ChaosGrenadeEntity(ServerLevel level, LivingEntity owner, GrenadeType grenadeType, ItemStack stack, boolean subMunition) {
		super(ModEntities.CHAOS_GRENADE.get(), owner, level, stack);
		this.grenadeType = grenadeType;
		this.isSubMunition = subMunition;
		if (subMunition) {
			this.bouncesLeft = 1;
		}
	}

	@Override
	protected Item getDefaultItem() {
		return switch (grenadeType) {
			case CLUSTER -> ModItems.CLUSTER_GRENADE.get();
			case VORTEX -> ModItems.VORTEX_GRENADE.get();
			case FREEZE -> ModItems.FREEZE_GRENADE.get();
			case BOUNCE -> ModItems.BOUNCE_GRENADE.get();
		};
	}

	@Override
	public void tick() {
		super.tick();
		ageTicks++;
		if (!level().isClientSide() && level() instanceof ServerLevel serverLevel) {
			if (ageTicks > Math.min(120, ChaosLuckyConfig.get().projectileTtlTicks)) {
				detonate(serverLevel);
				return;
			}
			if (ageTicks % 3 == 0) {
				serverLevel.sendParticles(new DustParticleOptions(grenadeType.colorRgb(), 1.0f), getX(), getY(), getZ(), 2, 0.05, 0.05, 0.05, 0.0);
			}
		}
	}

	@Override
	protected void onHit(HitResult hitResult) {
		if (grenadeType == GrenadeType.BOUNCE && bouncesLeft > 0 && hitResult instanceof BlockHitResult bhr) {
			bouncesLeft--;
			if (!level().isClientSide() && level() instanceof ServerLevel serverLevel) {
				triggerBounceWave(serverLevel, position());
			}
			Vec3 v = getDeltaMovement();
			var n = bhr.getDirection();
			double bx = n.getStepX() != 0 ? -v.x * 0.72 : v.x * 0.85;
			double by = n.getStepY() != 0 ? Math.max(0.45, Math.abs(v.y) * 0.78) : Math.max(0.28, v.y);
			double bz = n.getStepZ() != 0 ? -v.z * 0.72 : v.z * 0.85;
			setDeltaMovement(bx, by, bz);
			return;
		}
		super.onHit(hitResult);
		if (!level().isClientSide() && level() instanceof ServerLevel serverLevel) {
			detonate(serverLevel);
		}
	}

	private void triggerBounceWave(ServerLevel level, Vec3 center) {
		ChaosUtil.playSound(level, center, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.1f, 1.25f);
		level.sendParticles(ParticleTypes.ITEM_SLIME, center.x, center.y, center.z, 18, 0.8, 0.3, 0.8, 0.15);
		AABB box = AABB.ofSize(center, 7.0, 5.0, 7.0);
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box)) {
			Vec3 dir = target.position().subtract(center);
			Vec3 horiz = dir.horizontalDistanceSqr() > 0.01 ? new Vec3(dir.x, 0, dir.z).normalize() : new Vec3(0, 0, 0);
			ChaosUtil.setVelocity(target, horiz.scale(0.85).add(0, 0.82, 0));
		}
	}

	private void detonate(ServerLevel level) {
		if (isRemoved()) return;
		Vec3 p = position();
		switch (grenadeType) {
			case CLUSTER -> detonateCluster(level, p);
			case VORTEX -> detonateVortex(level, p);
			case FREEZE -> detonateFreeze(level, p);
			case BOUNCE -> triggerBounceWave(level, p);
		}
		discard();
	}

	private void detonateCluster(ServerLevel level, Vec3 p) {
		boolean breakBlocks = ChaosLuckyConfig.get().tntBlockDamage && !isSubMunition;
		level.explode(this, p.x, p.y, p.z, isSubMunition ? 1.8f : 2.3f, false, breakBlocks ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
		if (!isSubMunition) {
			Entity owner = getOwner();
			LivingEntity livingOwner = owner instanceof LivingEntity le ? le : null;
			var rng = level.getRandom();
			for (int i = 0; i < 4; i++) {
				double angle = (Math.PI * 2.0 * i) / 4.0 + rng.nextDouble() * 0.4;
				ChaosGrenadeEntity sub = new ChaosGrenadeEntity(level, livingOwner, GrenadeType.CLUSTER, new ItemStack(ModItems.CLUSTER_GRENADE.get()), true);
				sub.setPos(p.x, p.y + 0.3, p.z);
				sub.setDeltaMovement(Math.cos(angle) * 0.34, 0.42 + rng.nextDouble() * 0.12, Math.sin(angle) * 0.34);
				level.addFreshEntity(sub);
			}
		}
	}

	private void detonateVortex(ServerLevel level, Vec3 p) {
		ChaosUtil.playSound(level, p, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.85f, 1.55f);
		Entity owner = getOwner();
		for (int pulse = 0; pulse < 3; pulse++) {
			final int idx = pulse;
			TelegraphScheduler.schedule(level, pulse * 8 + 1, () -> {
				level.sendParticles(ParticleTypes.PORTAL, p.x, p.y + 0.5, p.z, 26, 1.2, 1.0, 1.2, 0.45);
				AABB box = AABB.ofSize(p, 12.0, 8.0, 12.0);
				List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box, e -> e != owner);
				for (LivingEntity target : targets) {
					Vec3 pull = p.subtract(target.position());
					double dist = Math.max(0.6, pull.length());
					Vec3 vel = pull.normalize().scale(Math.min(1.15, 0.45 + 1.8 / dist));
					ChaosUtil.setVelocity(target, new Vec3(vel.x, Math.max(0.18, vel.y), vel.z));
					if (idx == 2) {
						target.hurtServer(level, level.damageSources().magic(), 7.0f);
					}
				}
				if (idx == 2) {
					ChaosUtil.playSound(level, p, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0f, 1.3f);
					level.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 0.5, p.z, 20, 0.8, 0.8, 0.8, 0.12);
				}
			});
		}
	}

	private void detonateFreeze(ServerLevel level, Vec3 p) {
		ChaosUtil.playSound(level, p, SoundEvents.SPLASH_POTION_BREAK, SoundSource.PLAYERS, 1.2f, 0.7f);
		ChaosUtil.playSound(level, p, SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1.0f, 1.1f);
		level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y + 0.4, p.z, 36, 2.2, 1.2, 2.2, 0.12);
		Entity owner = getOwner();
		AABB box = AABB.ofSize(p, 10.0, 6.0, 10.0);
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != owner)) {
			target.setTicksFrozen(Math.min(300, target.getTicksFrozen() + 180));
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, 3));
			target.hurtServer(level, level.damageSources().freeze(), 5.0f);
		}
		int ttl = ChaosLuckyConfig.get().temporaryBlockTtlTicks;
		BlockPos center = BlockPos.containing(p);
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				if (dx * dx + dz * dz > 10) continue;
				BlockPos bp = center.offset(dx, -1, dz);
				if (level.isLoaded(bp) && level.getBlockState(bp).isSolidRender()) {
					TickBudgetedBlockQueue.enqueueTemporary(level, bp, Blocks.PACKED_ICE.defaultBlockState(), ttl, false);
				}
			}
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString("GrenadeType", grenadeType.name());
		output.putInt("AgeTicks", ageTicks);
		output.putInt("BouncesLeft", bouncesLeft);
		output.putBoolean("SubMunition", isSubMunition);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		grenadeType = GrenadeType.fromName(input.getStringOr("GrenadeType", "CLUSTER"));
		ageTicks = input.getIntOr("AgeTicks", 0);
		bouncesLeft = input.getIntOr("BouncesLeft", 3);
		isSubMunition = input.getBooleanOr("SubMunition", false);
	}
}
