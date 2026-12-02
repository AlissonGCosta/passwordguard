package br.costa.passwordguard.repository;

import br.costa.passwordguard.entity.PasswordEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PasswordRepository extends JpaRepository<PasswordEntity, Integer> {
}
