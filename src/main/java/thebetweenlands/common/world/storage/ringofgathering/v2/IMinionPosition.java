package thebetweenlands.common.world.storage.ringofgathering.v2;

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
