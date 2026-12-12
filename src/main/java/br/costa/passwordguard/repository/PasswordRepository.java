package br.costa.passwordguard.repository;

import br.costa.passwordguard.entity.PasswordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PasswordRepository extends JpaRepository<PasswordEntity, Integer> {

    boolean existsByUserEntity_Id(Integer userId);

    Optional<PasswordEntity> findByIdAndUserEntity_Id(Integer passwordId, Integer userId);
}
