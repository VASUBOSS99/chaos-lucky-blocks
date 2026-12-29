package com.chaoslucky;

import com.chaoslucky.block.LuckyBlock;
import com.chaoslucky.boss.ChaosBossManager;
import com.chaoslucky.command.ModCommands;
import com.chaoslucky.config.ChaosLuckyConfig;
import com.chaoslucky.item.BladeOfChaosItem;
import com.chaoslucky.item.ChaosTotemHandler;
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
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ChaosLuckyMod.MOD_ID)
public class ChaosLuckyMod {
	public static final String MOD_ID = "chaoslucky";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public ChaosLuckyMod(IEventBus modEventBus) {
		ChaosLuckyConfig.load();

		ModBlocks.BLOCKS.register(modEventBus);
		ModItems.ITEMS.register(modEventBus);
		ModEntities.ENTITY_TYPES.register(modEventBus);
		ModCreativeTabs.TABS.register(modEventBus);
		modEventBus.addListener(ChaosPayloads::registerPayloads);

		JackpotOutcomes.registerAll();
		ChaosOutcomes.registerAll();
		DangerousOutcomes.registerAll();
		DeadlyOutcomes.registerAll();
		OutcomeRegistry.finalizeConfigDefaults();

		NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
		NeoForge.EVENT_BUS.addListener(this::onBlockBreak);
		NeoForge.EVENT_BUS.addListener(this::onLivingDeath);
		NeoForge.EVENT_BUS.addListener(this::onServerTick);
		NeoForge.EVENT_BUS.addListener(this::onLevelTick);
		NeoForge.EVENT_BUS.addListener(this::onLevelUnload);
		NeoForge.EVENT_BUS.addListener(this::onServerStopping);
		NeoForge.EVENT_BUS.addListener(this::onPlayerLogout);

		LOGGER.info("Chaos Lucky Blocks (NeoForge 26.1) initialized with {} outcomes.", OutcomeRegistry.size());
	}

	private void onRegisterCommands(RegisterCommandsEvent event) {
		ModCommands.register(event.getDispatcher());
	}

	private void onBlockBreak(BlockEvent.BreakEvent event) {
		if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;
		if (!(event.getPlayer() instanceof ServerPlayer serverPlayer)) return;
		if (!(event.getState().getBlock() instanceof LuckyBlock luckyBlock)) return;
		if (serverPlayer.isCreative() && serverPlayer.isShiftKeyDown()) return;

		var pos = event.getPos();
		// Schedule outcome 1 tick later on the main thread after the break completes cleanly
		TelegraphScheduler.schedule(serverLevel, 1, serverPlayer.getUUID(), () -> {
			if (serverPlayer.isRemoved()) return;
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
	}

	private void onLivingDeath(LivingDeathEvent event) {
		if (ChaosTotemHandler.trySavePlayer(event.getEntity())) {
			event.setCanceled(true);
			return;
		}
		var killer = event.getSource().getEntity();
		ChaosBossManager.onEntityDeath(event.getEntity(), killer);
		if (killer instanceof ServerPlayer sp && sp.getMainHandItem().is(ModItems.BLADE_OF_CHAOS.get())) {
			BladeOfChaosItem.onKillWithBlade(sp);
		}
	}

	private void onServerTick(ServerTickEvent.Post event) {
		GunStateManager.tickServer(event.getServer());
		ChaosBossManager.tickServer(event.getServer());
	}

	private void onLevelTick(LevelTickEvent.Post event) {
		if (event.getLevel() instanceof ServerLevel sl) {
			TickBudgetedBlockQueue.tickLevel(sl);
			TelegraphScheduler.tickLevel(sl);
		}
	}

	private void onLevelUnload(LevelEvent.Unload event) {
		if (event.getLevel() instanceof ServerLevel sl) {
			TickBudgetedBlockQueue.clearLevel(sl.dimension());
			TelegraphScheduler.clearLevel(sl.dimension());
		}
	}

	private void onServerStopping(ServerStoppingEvent event) {
		TickBudgetedBlockQueue.clearAll(event.getServer());
		TelegraphScheduler.clearAll();
		ChaosBossManager.clearAll();
	}

	private void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
		var uuid = event.getEntity().getUUID();
		TelegraphScheduler.clearPlayer(uuid);
		GunStateManager.clearPlayer(uuid);
		BladeOfChaosItem.clearPlayer(uuid);
	}
}
