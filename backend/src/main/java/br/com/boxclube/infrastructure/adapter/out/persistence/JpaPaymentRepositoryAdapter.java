package br.com.boxclube.infrastructure.adapter.out.persistence;

import br.com.boxclube.application.port.out.PaymentRepositoryPort;
import br.com.boxclube.domain.exception.ResourceNotFoundException;
import br.com.boxclube.domain.model.Payment;
import br.com.boxclube.infrastructure.adapter.out.persistence.mapper.DomainPersistenceMapper;
import br.com.boxclube.infrastructure.adapter.out.persistence.repository.SpringDataInvoiceRepository;
import br.com.boxclube.infrastructure.adapter.out.persistence.repository.SpringDataPaymentRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class JpaPaymentRepositoryAdapter implements PaymentRepositoryPort {

	private final SpringDataPaymentRepository repository;
	private final SpringDataInvoiceRepository invoiceRepository;

	public JpaPaymentRepositoryAdapter(
			SpringDataPaymentRepository repository,
			SpringDataInvoiceRepository invoiceRepository
	) {
		this.repository = repository;
		this.invoiceRepository = invoiceRepository;
	}

	@Override
	public Optional<Payment> findById(UUID id) {
		return repository.findById(id).map(DomainPersistenceMapper::toDomain);
	}

	@Override
	public Optional<Payment> findByExternalTxId(String externalTxId) {
		return repository.findByExternalTxIdForUpdate(externalTxId).map(DomainPersistenceMapper::toDomain);
	}

	@Override
	public Optional<Payment> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey) {
		return repository.findByUserIdAndIdempotencyKey(userId, idempotencyKey).map(DomainPersistenceMapper::toDomain);
	}

	@Override
	public List<Payment> findAllByUserId(UUID userId) {
		return repository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
				.map(DomainPersistenceMapper::toDomain)
				.toList();
	}

	@Override
	public Optional<UUID> findOwnerUserIdByPaymentId(UUID paymentId) {
		return repository.findOwnerUserIdByPaymentId(paymentId);
	}

	@Override
	public Payment save(Payment payment) {
		UUID userId = invoiceRepository.findOwnerUserIdByInvoiceId(payment.invoiceId())
				.orElseThrow(() -> new ResourceNotFoundException("Fatura nao encontrada ao salvar pagamento."));
		return DomainPersistenceMapper.toDomain(
				repository.saveAndFlush(DomainPersistenceMapper.toEntity(payment, userId)));
	}
}
