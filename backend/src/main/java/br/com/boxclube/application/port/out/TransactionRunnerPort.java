package br.com.boxclube.application.port.out;

import java.util.function.Supplier;

public interface TransactionRunnerPort {
	<T> T executeInTransaction(Supplier<T> action);

	default void runInTransaction(Runnable action) {
		executeInTransaction(() -> {
			action.run();
			return null;
		});
	}
}
