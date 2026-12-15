package br.com.petshop.servico.repository;

import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import br.com.petshop.servico.model.Servico;

public interface ServicoRepository extends JpaRepository<Servico, UUID> {
    Page<Servico> findByAtivo(boolean ativo, Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Servico s where s.id = :id")
    Optional<Servico> buscarParaAlteracao(@Param("id") UUID id);
}
