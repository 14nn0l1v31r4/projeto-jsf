package br.com.boxclube.infrastructure.adapter.out.persistence;

import br.com.boxclube.application.port.out.UserRepositoryPort;
import br.com.boxclube.domain.model.User;
import br.com.boxclube.infrastructure.adapter.out.persistence.mapper.DomainPersistenceMapper;
import br.com.boxclube.infrastructure.adapter.out.persistence.repository.SpringDataUserRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class JpaUserRepositoryAdapter implements UserRepositoryPort {

	private final SpringDataUserRepository repository;

	public JpaUserRepositoryAdapter(SpringDataUserRepository repository) {
		this.repository = repository;
	}

	@Override
	public Optional<User> findByEmail(String email) {
		return repository.findByEmail(email).map(DomainPersistenceMapper::toDomain);
	}

	@Override
	public Optional<User> findById(UUID id) {
		return repository.findById(id).map(DomainPersistenceMapper::toDomain);
	}

	@Override
	public boolean existsByEmail(String email) {
		return repository.existsByEmail(email);
	}

	@Override
	public User save(User user) {
		return DomainPersistenceMapper.toDomain(repository.saveAndFlush(DomainPersistenceMapper.toEntity(user)));
	}
}
