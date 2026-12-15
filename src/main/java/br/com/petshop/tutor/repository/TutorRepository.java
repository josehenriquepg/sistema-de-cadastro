package br.com.petshop.tutor.repository;

import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import br.com.petshop.tutor.model.Tutor;

public interface TutorRepository extends JpaRepository<Tutor, UUID> {
    Page<Tutor> findByAtivo(boolean ativo, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Tutor t where t.id = :id")
    Optional<Tutor> buscarParaAlteracao(@Param("id") UUID id);
}
