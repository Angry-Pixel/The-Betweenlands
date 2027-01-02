package thebetweenlands.api.minion.entry.data;

import javax.annotation.Nonnull;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

public interface IMinionPosition {

	@Nonnull
	public ResourceKey<Level> getDimensionKey();

	@Nonnull
	public ChunkPos getChunkPosition();
	
}
