package thebetweenlands.api.minion.entry;

import javax.annotation.Nullable;

public interface IMinionEntry extends IMinionUUID {
	
	/**
	 * Does this minion entry have an initialized instance?
	 * @return {@code true} if and only if this entry has an initialized instance
	 * 
	 * @pure
	 * @ensures \result <==> this.getInstance() != null
	 */
	public boolean isInitialized();
	
	/**
	 * {@return the initialized minion instance associated with this entry,
	 *          or {@code null} if this entry is not initialized}
	 * 
	 * @pure
	 * @ensures this.isInitialized() <==> \result != null
	 * @ensures this.isInitialized()  ==> Objects.equals(this.getUUID(), \result.getUUID())
	 */
	@Nullable
	public IMinionAccessor getInstance();
	
}
