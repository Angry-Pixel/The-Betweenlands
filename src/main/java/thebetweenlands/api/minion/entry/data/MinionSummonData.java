package thebetweenlands.api.minion.entry.data;

import java.util.Objects;

import thebetweenlands.api.minion.IMinionSummonType;

public record MinionSummonData<T>(IMinionSummonType<T> type, T config) {
	
	public MinionSummonData {
		Objects.requireNonNull(type);
		Objects.requireNonNull(config);
	}
	
}
