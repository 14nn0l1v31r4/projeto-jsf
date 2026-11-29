package br.com.boxclube.application.port.out;

import br.com.boxclube.domain.model.BoxItem;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface BoxItemRepositoryPort {
	List<BoxItem> findAllActive();

	List<BoxItem> findAllActiveByCatalogId(UUID catalogId);

	List<BoxItem> findAllActiveByIds(Collection<UUID> ids);

	List<BoxItem> findAllByIds(Collection<UUID> ids);
}
