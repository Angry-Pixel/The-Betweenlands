package thebetweenlands.api.minion.entry.data;

import java.util.Objects;

import thebetweenlands.api.minion.IMinionResurrectionType;

public record MinionResurrectionData<T>(IMinionResurrectionType<T> type, T config) {
	
	public MinionResurrectionData {
		Objects.requireNonNull(type);
		Objects.requireNonNull(config);
	}
	
}
