package thebetweenlands.common.item.equipment;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import thebetweenlands.common.handler.RingOfGatheringHandler;
import thebetweenlands.common.registries.DataComponentRegistry;
import thebetweenlands.common.world.storage.ringofgathering.instance.RingOfGatheringData;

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
		
		if (ownerData != null && !ownerData.hasRingEquipped()) {
			ownerData.setHasRingEquipped(true);
			ownerData.markDirty();
		}
	}
	
	@Override
	public void onUnequip(ItemStack stack, Entity entity, Container inventory) {
		RingOfGatheringData ownerData = RingOfGatheringHandler.getPlayerData(entity.level(), entity);
		
		if (ownerData != null && ownerData.hasRingEquipped()) {
			ownerData.setHasRingEquipped(false);
			ownerData.markDirty();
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
