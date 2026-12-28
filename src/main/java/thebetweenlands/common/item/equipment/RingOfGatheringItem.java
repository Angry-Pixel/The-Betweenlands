package thebetweenlands.common.item.equipment;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import thebetweenlands.common.handler.RingOfGatheringHandler;
import thebetweenlands.common.registries.DataComponentRegistry;
import thebetweenlands.common.world.storage.ringofgathering.v2.RingOfGatheringData;

public class RingOfGatheringItem extends RingItem {

	public RingOfGatheringItem(Properties properties) {
		super(properties);
	}

	@Override
	MutableComponent getUsageTooltip() {
		return Component.empty();
	}
	
	
	@Override
	public void onEquipmentTick(ItemStack stack, Entity entity, Container inventory) {
		RingOfGatheringData ownerData = RingOfGatheringHandler.getPlayerData(entity.level(), entity);
		
		if (ownerData != null) {
			ownerData.setHasRingEquipped(true);
		}
	}
	
	@Override
	public void postUnequip(ItemStack stack, Entity entity, Container inventory) {
		// Has to be in postUnequip because they might have a second ring equipped
		RingOfGatheringData ownerData = RingOfGatheringHandler.getPlayerData(entity.level(), entity);
		
		if (ownerData != null) {
			ownerData.setHasRingEquipped(RingOfGatheringData.hasRingEquipped(entity));
		}
	}
	
	@Override
	public boolean isFoil(ItemStack stack) {
		return stack.has(DataComponentRegistry.RING_ACTIVE) && stack.get(DataComponentRegistry.RING_ACTIVE);
	}

	@Override
	public void onKeybindState(Player player, ItemStack stack, Container inventory, boolean active) {
		// TODO Auto-generated method stub
		
	}

}
