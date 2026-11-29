package br.com.boxclube.application.port.in;

import br.com.boxclube.domain.model.Payment;

import java.util.List;
import java.util.UUID;

public interface ListMyPaymentsUseCase {
	List<Payment> listByUser(UUID userId);
}
