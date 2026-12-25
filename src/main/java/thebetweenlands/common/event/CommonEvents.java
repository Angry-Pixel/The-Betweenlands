package thebetweenlands.common.event;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import thebetweenlands.common.component.entity.SwarmedData;
import thebetweenlands.common.handler.ArmorHandler;
import thebetweenlands.common.handler.AttackDamageHandler;
import thebetweenlands.common.handler.CorrosionHandler;
import thebetweenlands.common.handler.CorrosiveBootsHandler;
import thebetweenlands.common.handler.ElixirCommonHandler;
import thebetweenlands.common.handler.EntitySpawnHandler;
import thebetweenlands.common.handler.EntityUnmountHandler;
import thebetweenlands.common.handler.EnvironmentEventHandler;
import thebetweenlands.common.handler.FoodSicknessHandler;
import thebetweenlands.common.handler.ItemEquipmentHandler;
import thebetweenlands.common.handler.MagicItemMagnetHandler;
import thebetweenlands.common.handler.OfflinePlayerDataHandler;
import thebetweenlands.common.handler.PlayerDecayHandler;
import thebetweenlands.common.handler.PlayerGunkHandler;
import thebetweenlands.common.handler.RingOfGatheringHandler;
import thebetweenlands.common.handler.ShieldHandler;
import thebetweenlands.common.handler.SimulacrumHandler;
import thebetweenlands.common.handler.VolarkiteMountHandler;
import thebetweenlands.common.handler.WorldEventHandler;
import thebetweenlands.common.handler.WorldSpawnerEventHandler;
import thebetweenlands.common.herblore.aspect.AspectManager;
import thebetweenlands.common.network.clientbound.SyncStaticAspectsPacket;
import thebetweenlands.common.registries.AttachmentRegistry;
import thebetweenlands.common.registries.DamageTypeRegistry;

public class CommonEvents {

	public static void init() {
		ArmorHandler.init();
		AttackDamageHandler.init();
		CorrosionHandler.init();
		ElixirCommonHandler.init();
		EnvironmentEventHandler.init();
		FoodSicknessHandler.init();
		ItemEquipmentHandler.init();
		PlayerDecayHandler.init();
		ShieldHandler.init();
		SimulacrumHandler.init();
		WorldEventHandler.init();
		PlayerGunkHandler.init();
		RingOfGatheringHandler.init();
		OfflinePlayerDataHandler.init();
		NeoForge.EVENT_BUS.register(WorldSpawnerEventHandler.class);
		NeoForge.EVENT_BUS.addListener(CommonEvents::syncAspects);
		NeoForge.EVENT_BUS.addListener(CommonEvents::tickSwarm);
		NeoForge.EVENT_BUS.addListener(EntitySpawnHandler::handleAmuletSpawns);
		NeoForge.EVENT_BUS.addListener(EntityUnmountHandler::onEntityMountEvent);
		NeoForge.EVENT_BUS.addListener(CorrosiveBootsHandler::onPlayerTick);
		NeoForge.EVENT_BUS.addListener(MagicItemMagnetHandler::onItemPickup);
		NeoForge.EVENT_BUS.addListener(VolarkiteMountHandler::onMountEvent);
		NeoForge.EVENT_BUS.addListener(VolarkiteMountHandler::onMountEvent);
	}

	static void syncAspects(EntityJoinLevelEvent event) {
		if (event.getEntity() instanceof ServerPlayer sp) {
			CompoundTag tag = new CompoundTag();
			AspectManager.get(event.getLevel()).saveStaticAspects(tag, event.getLevel().registryAccess());
			PacketDistributor.sendToPlayer(sp, new SyncStaticAspectsPacket(tag));
		}
	}

	static void tickSwarm(PlayerTickEvent.Post event) {
		if (!event.getEntity().level().isClientSide()) {
			Player player = event.getEntity();
			SwarmedData cap = player.getData(AttachmentRegistry.SWARMED);

			Entity source = cap.getSwarmSource();
			if (source != null && !source.isAlive()) {
				source = null;
				cap.setSwarmSource(null);
			}

			if (cap.getHurtTimer() > 0) {
				cap.setHurtTimer(cap.getHurtTimer() - 1);
			}

			if (cap.getSwarmedStrength() > 0) {
				if (player.isInWater() || player.isOnFire()) {
					cap.setSwarmedStrength(0);
				} else if (player.swinging || (player.getY() - player.yo) > 0.1f || player.isShiftKeyDown()) {
					cap.setSwarmedStrength(cap.getSwarmedStrength() - 0.01f);
					cap.setHurtTimer(5);
					player.setShiftKeyDown(false);
				}

				float dYaw = Mth.wrapDegrees(player.getYRot() - cap.getLastYaw());
				float dPitch = Mth.wrapDegrees(player.getXRot() - cap.getLastPitch());
				float ddYaw = Mth.wrapDegrees(dYaw - cap.getLastYawDelta());
				float ddPitch = Mth.wrapDegrees(dPitch - cap.getLastPitchDelta());
				float ddRot = Mth.sqrt(ddYaw * ddYaw + ddPitch * ddPitch);

				if (ddRot > 30) {
					cap.setSwarmedStrength(cap.getSwarmedStrength() - (ddRot - 30) * 0.001f);
				}

				cap.setLastRotations(player.getYRot(), player.getXRot());
				cap.setLastRotationDeltas(dYaw, dPitch);
			}

			if (cap.getSwarmedStrength() < 0.1f) {
				cap.setSwarmedStrength(cap.getSwarmedStrength() - 0.0005f);
			} else {
				cap.setDamageTimer(cap.getDamageTimer() + 1);

				if (cap.getDamageTimer() > 15 + (1.0f - cap.getSwarmedStrength()) * 75) {
					cap.setDamageTimer(0);

					float damage = Math.max(0, Math.min(player.getHealth() - 1.0f, cap.getDamage()));

					if (damage > 0) {
						player.hurt(player.damageSources().source(DamageTypeRegistry.SWARM, source), damage);
					}
				}
			}
			player.syncData(AttachmentRegistry.SWARMED);
		}
	}
}
