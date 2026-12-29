package com.chaoslucky.item;

import com.chaoslucky.config.ChaosLuckyConfig;
import com.chaoslucky.entity.ChaosRocketEntity;
import com.chaoslucky.network.ChaosPayloads;
import com.chaoslucky.util.ChaosUtil;
import com.chaoslucky.util.TickBudgetedBlockQueue;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

public class GunItem extends Item {
	private final GunSpec spec;

	public GunItem(GunSpec spec, Properties properties) {
		super(properties);
		this.spec = spec;
	}

	public GunSpec spec() {
		return spec;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		// Actual fire is handled via FireGunPayload on client->server so both tap and auto-hold feel snappy.
		// Fallback for single-click contexts on server:
		if (!level.isClientSide() && player instanceof ServerPlayer sp && !spec.autoFire()) {
			fireAuthoritative(sp, sp.getItemInHand(hand));
		}
		return InteractionResult.SUCCESS;
	}

	public void fireAuthoritative(ServerPlayer player, ItemStack stack) {
		if (!GunStateManager.canFire(player, spec)) {
			return;
		}
		ServerLevel level = player.level();
		int ammo = GunStateManager.getAmmo(stack, spec);
		if (ammo <= 0) {
			ChaosUtil.playSound(level, player.position(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.7f, 1.8f);
			GunStateManager.startReload(player, stack, this);
			return;
		}

		GunStateManager.setAmmo(stack, ammo - 1);
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle().normalize();

		if (spec.rocketProjectile()) {
			Vec3 origin = eye.add(look.scale(0.8));
			ChaosRocketEntity rocket = new ChaosRocketEntity(level, player, origin, look.scale(1.65));
			level.addFreshEntity(rocket);
			ChaosUtil.playSound(level, eye, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.2f, 0.7f);
			PacketDistributor.sendToPlayer(player, new ChaosPayloads.GunFeedbackPayload(
				origin.x, origin.y, origin.z,
				origin.x + look.x * 2.0, origin.y + look.y * 2.0, origin.z + look.z * 2.0,
				spec.tracerColorRgb(), spec.recoilPitch(), false
			));
		} else {
			boolean hitAny = false;
			Vec3 lastEnd = eye.add(look.scale(spec.range()));
			for (int p = 0; p < spec.pellets(); p++) {
				Vec3 dir = applySpread(level, look, spec.spread());
				ShotResult result = performHitscan(level, player, eye, dir);
				lastEnd = result.endPos();
				hitAny |= result.hitEntity();
				// Throttle server-side tracer particles cleanly
				if (p < 3) {
					spawnTracerParticles(level, eye.add(look.scale(0.6)), result.endPos());
				}
			}
			playFireSound(level, eye);
			PacketDistributor.sendToPlayer(player, new ChaosPayloads.GunFeedbackPayload(
				eye.x, eye.y - 0.15, eye.z,
				lastEnd.x, lastEnd.y, lastEnd.z,
				spec.tracerColorRgb(), spec.recoilPitch(), hitAny
			));
		}

		int left = GunStateManager.getAmmo(stack, spec);
		ChaosUtil.sendActionBar(
			player,
			Component.literal(left + " / " + spec.magSize() + (left == 0 ? "  [R] RELOAD" : ""))
				.withStyle(left == 0 ? ChatFormatting.RED : (spec.energyRecharge() ? ChatFormatting.AQUA : ChatFormatting.GOLD))
		);
	}

	private record ShotResult(Vec3 endPos, boolean hitEntity) {}

	private ShotResult performHitscan(ServerLevel level, ServerPlayer shooter, Vec3 start, Vec3 dir) {
		Vec3 maxEnd = start.add(dir.scale(spec.range()));
		BlockHitResult blockHit = level.clip(new ClipContext(start, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
		double blockDist = blockHit.getType() == HitResult.Type.MISS ? spec.range() : blockHit.getLocation().distanceTo(start);
		Vec3 clampedEnd = start.add(dir.scale(blockDist));

		AABB searchBox = new AABB(start, clampedEnd).inflate(0.7);
		List<EntityHit> hits = new ArrayList<>();
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, searchBox, e -> e != shooter && e.isAlive() && !e.isSpectator())) {
			AABB expanded = target.getBoundingBox().inflate(0.28);
			var opt = expanded.clip(start, clampedEnd);
			if (opt.isPresent()) {
				hits.add(new EntityHit(target, opt.get(), opt.get().distanceTo(start)));
			}
		}
		hits.sort(Comparator.comparingDouble(EntityHit::dist));

		boolean hitEntity = false;
		int maxTargets = spec.piercing() ? 4 : 1;
		int hitCount = 0;
		Vec3 finalEnd = clampedEnd;

		for (EntityHit hit : hits) {
			if (hitCount >= maxTargets) break;
			LivingEntity target = hit.entity();
			hitCount++;
			hitEntity = true;
			finalEnd = hit.pos();

			target.hurtServer(level, level.damageSources().playerAttack(shooter), spec.damage());
			if (spec.knockback() > 0f) {
				ChaosUtil.addVelocity(target, dir.scale(spec.knockback() * 0.48).add(0, 0.14, 0));
			}
			if (spec.freezeEffect()) {
				target.setTicksFrozen(Math.min(280, target.getTicksFrozen() + 55));
				target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 2));
				level.sendParticles(ParticleTypes.SNOWFLAKE, hit.pos().x, hit.pos().y, hit.pos().z, 4, 0.15, 0.15, 0.15, 0.04);
			} else {
				level.sendParticles(ParticleTypes.CRIT, hit.pos().x, hit.pos().y, hit.pos().z, 3, 0.1, 0.1, 0.1, 0.08);
			}
		}

		// Freeze ray paints temporary melting frost onto hit blocks
		if (spec.freezeEffect() && blockHit.getType() == HitResult.Type.BLOCK && (!spec.piercing() || hitCount < maxTargets)) {
			BlockPos bp = blockHit.getBlockPos();
			if (level.isLoaded(bp) && level.getBlockState(bp).isSolidRender()) {
				TickBudgetedBlockQueue.enqueueTemporary(level, bp, Blocks.ICE.defaultBlockState(), Math.min(140, ChaosLuckyConfig.get().temporaryBlockTtlTicks), false);
			}
			level.sendParticles(ParticleTypes.SNOWFLAKE, clampedEnd.x, clampedEnd.y, clampedEnd.z, 3, 0.2, 0.2, 0.2, 0.02);
		} else if (!hitEntity && blockHit.getType() == HitResult.Type.BLOCK) {
			level.sendParticles(ParticleTypes.SMOKE, clampedEnd.x, clampedEnd.y, clampedEnd.z, 2, 0.05, 0.05, 0.05, 0.01);
		}

		return new ShotResult(spec.piercing() ? clampedEnd : finalEnd, hitEntity);
	}

	private record EntityHit(LivingEntity entity, Vec3 pos, double dist) {}

	private void spawnTracerParticles(ServerLevel level, Vec3 start, Vec3 end) {
		double dist = start.distanceTo(end);
		int steps = Math.clamp((int) (dist / (spec.piercing() ? 1.5 : 2.5)), 2, 16);
		DustParticleOptions dust = new DustParticleOptions(spec.tracerColorRgb(), spec.piercing() ? 1.15f : 0.85f);
		for (int i = 1; i <= steps; i++) {
			double t = (double) i / steps;
			double x = start.x + (end.x - start.x) * t;
			double y = start.y + (end.y - start.y) * t;
			double z = start.z + (end.z - start.z) * t;
			level.sendParticles(dust, x, y, z, 1, 0, 0, 0, 0);
		}
	}

	private void playFireSound(ServerLevel level, Vec3 pos) {
		if (spec.piercing()) {
			ChaosUtil.playSound(level, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 1.85f);
			ChaosUtil.playSound(level, pos, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.65f, 1.9f);
		} else if (spec.freezeEffect()) {
			ChaosUtil.playSound(level, pos, SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 0.35f, 1.85f);
		} else if (spec.pellets() > 1) {
			ChaosUtil.playSound(level, pos, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.55f, 1.55f);
		} else if (spec.autoFire()) {
			ChaosUtil.playSound(level, pos, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.7f, 1.5f);
		} else {
			ChaosUtil.playSound(level, pos, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.95f, 0.95f);
		}
	}

	private Vec3 applySpread(ServerLevel level, Vec3 look, float spread) {
		if (spread <= 0f) return look;
		var rng = level.getRandom();
		return look.add(
			(rng.nextDouble() - 0.5) * 2.0 * spread,
			(rng.nextDouble() - 0.5) * 2.0 * spread,
			(rng.nextDouble() - 0.5) * 2.0 * spread
		).normalize();
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
		int ammo = GunStateManager.getAmmo(stack, spec);
		tooltip.accept(Component.literal("Ammo: " + ammo + " / " + spec.magSize() + " (" + spec.ammoName() + ")").withStyle(ChatFormatting.GRAY));
		tooltip.accept(Component.literal(spec.rocketProjectile() ? "Explosive Rocket" : ("DMG: " + (spec.pellets() > 1 ? spec.pellets() + "x" + spec.damage() : spec.damage()))).withStyle(ChatFormatting.GOLD));
		tooltip.accept(Component.literal("Right-Click: Fire  |  [R]: Reload").withStyle(ChatFormatting.DARK_AQUA));
	}
}
