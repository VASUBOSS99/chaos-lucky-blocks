package com.chaoslucky;

import com.chaoslucky.block.LuckyBlock;
import com.chaoslucky.boss.ChaosBossManager;
import com.chaoslucky.command.ModCommands;
import com.chaoslucky.config.ChaosLuckyConfig;
import com.chaoslucky.item.BladeOfChaosItem;
import com.chaoslucky.item.ChaosTotemHandler;
import com.chaoslucky.item.GunItem;
import com.chaoslucky.item.GunStateManager;
import com.chaoslucky.network.ChaosPayloads;
import com.chaoslucky.outcome.ChaosOutcomes;
import com.chaoslucky.outcome.DangerousOutcomes;
import com.chaoslucky.outcome.DeadlyOutcomes;
import com.chaoslucky.outcome.JackpotOutcomes;
import com.chaoslucky.outcome.LuckyOutcome;
import com.chaoslucky.outcome.OutcomeRegistry;
import com.chaoslucky.progress.LuckyProgressData;
import com.chaoslucky.registry.ModBlocks;
import com.chaoslucky.registry.ModCreativeTabs;
import com.chaoslucky.registry.ModEntities;
import com.chaoslucky.registry.ModItems;
import com.chaoslucky.util.ChaosUtil;
import com.chaoslucky.util.TelegraphScheduler;
import com.chaoslucky.util.TickBudgetedBlockQueue;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ChaosLuckyMod implements ModInitializer {
	public static final String MOD_ID = "chaoslucky";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ChaosLuckyConfig.load();
		ModBlocks.initialize();
		ModItems.initialize();
		ModEntities.initialize();
		ModCreativeTabs.initialize();
		ChaosPayloads.registerTypes();
		ChaosTotemHandler.register();

		// Register all 41 outcomes across the four tiers and sync defaults to config/chaoslucky.json
		JackpotOutcomes.registerAll();
		ChaosOutcomes.registerAll();
		DangerousOutcomes.registerAll();
		DeadlyOutcomes.registerAll();
		OutcomeRegistry.finalizeConfigDefaults();

		// Serverbound networking receivers
		ServerPlayNetworking.registerGlobalReceiver(ChaosPayloads.FireGunPayload.ID, (payload, context) -> {
			ServerPlayer player = context.player();
			context.server().execute(() -> {
				InteractionHand hand = payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
				ItemStack stack = player.getItemInHand(hand);
				if (stack.getItem() instanceof GunItem gun) {
					gun.fireAuthoritative(player, stack);
				}
			});
		});

		ServerPlayNetworking.registerGlobalReceiver(ChaosPayloads.ReloadGunPayload.ID, (payload, context) -> {
			ServerPlayer player = context.player();
			context.server().execute(() -> {
				ItemStack stack = player.getMainHandItem();
				if (stack.getItem() instanceof GunItem gun) {
					GunStateManager.startReload(player, stack, gun);
				}
			});
		});

		ServerPlayNetworking.registerGlobalReceiver(ChaosPayloads.JetpackThrustPayload.ID, (payload, context) -> {
			ServerPlayer player = context.player();
			context.server().execute(() -> GunStateManager.handleJetpackThrust(player));
		});

		// Blade of Chaos kill-siphon + Boss death guaranteed drops
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
			var killer = damageSource.getEntity();
			ChaosBossManager.onEntityDeath(entity, killer);
			if (killer instanceof ServerPlayer sp && sp.getMainHandItem().is(ModItems.BLADE_OF_CHAOS)) {
				BladeOfChaosItem.onKillWithBlade(sp);
			}
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> ModCommands.register(dispatcher));

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			GunStateManager.tickServer(server);
			ChaosBossManager.tickServer(server);
		});
		ServerTickEvents.END_WORLD_TICK.register(level -> {
			TickBudgetedBlockQueue.tickLevel(level);
			TelegraphScheduler.tickLevel(level);
		});

		ServerWorldEvents.UNLOAD.register((server, level) -> {
			TickBudgetedBlockQueue.clearLevel(level.dimension());
			TelegraphScheduler.clearLevel(level.dimension());
		});

		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			TickBudgetedBlockQueue.clearAll(server);
			TelegraphScheduler.clearAll();
			ChaosBossManager.clearAll();
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			var uuid = handler.player.getUUID();
			TelegraphScheduler.clearPlayer(uuid);
			GunStateManager.clearPlayer(uuid);
			BladeOfChaosItem.clearPlayer(uuid);
		});

		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (level.isClientSide() || !(state.getBlock() instanceof LuckyBlock luckyBlock)) {
				return;
			}
			if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
				return;
			}
			if (player.isCreative() && player.isShiftKeyDown()) {
				return;
			}
			LuckyOutcome outcome = OutcomeRegistry.roll(luckyBlock.variant());
			OutcomeRegistry.trigger(outcome, serverLevel, serverPlayer, pos);

			LuckyProgressData progress = LuckyProgressData.get(serverLevel);
			boolean hitMilestone = progress.incrementAndCheckMilestone(serverPlayer);
			int count = progress.getCount(serverPlayer.getUUID());
			int goal = ChaosLuckyConfig.get().milestoneCount;
			ChaosUtil.sendActionBar(
				serverPlayer,
				Component.literal("Lucky Progress: " + count + " / " + goal)
					.withStyle(hitMilestone ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GOLD, ChatFormatting.BOLD)
			);
			if (hitMilestone) {
				ChaosBossManager.triggerFinaleEvent(serverLevel, serverPlayer);
			}
		});

		LOGGER.info("Chaos Lucky Blocks initialized ({} outcomes loaded).", OutcomeRegistry.size());
	}
}
