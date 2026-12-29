package com.chaoslucky.entity;

import com.chaoslucky.config.ChaosLuckyConfig;
import com.chaoslucky.registry.ModEntities;
import com.chaoslucky.registry.ModItems;
import com.chaoslucky.util.ChaosUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class ChaosRocketEntity extends ThrowableItemProjectile {
	private int ageTicks = 0;

	public ChaosRocketEntity(EntityType<? extends ChaosRocketEntity> type, Level level) {
		super(type, level);
	}

	public ChaosRocketEntity(ServerLevel level, LivingEntity owner, Vec3 origin, Vec3 velocity) {
		super(ModEntities.CHAOS_ROCKET.get(), owner, level, new ItemStack(ModItems.ROCKET_AMMO.get()));
		setPos(origin.x, origin.y, origin.z);
		setNoGravity(true);
		setDeltaMovement(velocity);
	}

	@Override
	protected Item getDefaultItem() {
		return ModItems.ROCKET_AMMO.get();
	}

	@Override
	protected double getDefaultGravity() {
		return 0.0;
	}

	@Override
	public void tick() {
		super.tick();
		ageTicks++;
		if (!level().isClientSide() && level() instanceof ServerLevel serverLevel) {
			if (ageTicks > ChaosLuckyConfig.get().projectileTtlTicks) {
				detonate(serverLevel);
				return;
			}
			// Throttled smoke trail to keep particle count low and FPS smooth
			if (ageTicks % 2 == 0) {
				serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 1, 0.04, 0.04, 0.04, 0.0);
				serverLevel.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 1, 0.02, 0.02, 0.02, 0.0);
			}
		}
	}

	@Override
	protected void onHit(HitResult hitResult) {
		super.onHit(hitResult);
		if (!level().isClientSide() && level() instanceof ServerLevel serverLevel) {
			detonate(serverLevel);
		}
	}

	private void detonate(ServerLevel serverLevel) {
		if (isRemoved()) return;
		Vec3 p = position();
		boolean breakBlocks = ChaosLuckyConfig.get().rpgBlockDamage;
		serverLevel.explode(
			this,
			p.x, p.y, p.z,
			breakBlocks ? 3.2f : 2.6f,
			false,
			breakBlocks ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE
		);
		serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, p.x, p.y, p.z, 1, 0, 0, 0, 0);
		ChaosUtil.playSound(serverLevel, p, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.3f, 0.85f);
		discard();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("AgeTicks", ageTicks);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		ageTicks = input.getIntOr("AgeTicks", 0);
	}
}
