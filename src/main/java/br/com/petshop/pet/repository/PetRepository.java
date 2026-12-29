package br.com.petshop.pet.repository;

import java.util.UUID;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import br.com.petshop.pet.model.Pet;

public interface PetRepository extends JpaRepository<Pet, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pet p where p.id = :id")
    Optional<Pet> buscarParaAlteracao(@Param("id") UUID id);

    @Query("select p from Pet p where (:ativo is null or p.ativo = :ativo) and (:tutorId is null or p.tutor.id = :tutorId)")
    @EntityGraph(attributePaths = "tutor")
    Page<Pet> listar(@Param("ativo") Boolean ativo, @Param("tutorId") UUID tutorId, Pageable pageable);
}
