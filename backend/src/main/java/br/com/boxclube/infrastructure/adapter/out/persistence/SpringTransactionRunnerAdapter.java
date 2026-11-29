package br.com.boxclube.infrastructure.adapter.out.persistence;

import br.com.boxclube.application.port.out.TransactionRunnerPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

@Component
public class SpringTransactionRunnerAdapter implements TransactionRunnerPort {

	private final TransactionTemplate transactionTemplate;

	public SpringTransactionRunnerAdapter(TransactionTemplate transactionTemplate) {
		this.transactionTemplate = transactionTemplate;
	}

	@Override
	public <T> T executeInTransaction(Supplier<T> action) {
		return transactionTemplate.execute(status -> action.get());
	}
}
