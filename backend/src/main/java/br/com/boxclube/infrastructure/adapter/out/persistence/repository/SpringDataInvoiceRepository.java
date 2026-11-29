package br.com.boxclube.infrastructure.adapter.out.persistence.repository;

import br.com.boxclube.domain.model.enums.InvoiceStatus;
import br.com.boxclube.infrastructure.adapter.out.persistence.entity.InvoiceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataInvoiceRepository extends JpaRepository<InvoiceEntity, UUID> {
	List<InvoiceEntity> findAllBySubscriptionIdAndStatus(UUID subscriptionId, InvoiceStatus status);

	@Query("""
			SELECT s.userId FROM InvoiceEntity i
			JOIN SubscriptionEntity s ON i.subscriptionId = s.id
			WHERE i.id = :invoiceId
			""")
	Optional<UUID> findOwnerUserIdByInvoiceId(@Param("invoiceId") UUID invoiceId);
}
