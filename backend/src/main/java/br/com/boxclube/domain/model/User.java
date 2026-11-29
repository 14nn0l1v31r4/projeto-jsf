package br.com.boxclube.domain.model;

import java.time.Instant;
import java.util.UUID;

public record User(
		UUID id,
		String name,
		String email,
		String passwordHash,
		String cpf,
		Instant createdAt
) {
}
