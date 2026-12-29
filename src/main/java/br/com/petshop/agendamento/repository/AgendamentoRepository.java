package br.com.petshop.agendamento.repository;

import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import br.com.petshop.agendamento.model.*;

public interface AgendamentoRepository extends JpaRepository<Agendamento, UUID>, JpaSpecificationExecutor<Agendamento> {
    @Query(value = "select id from petshop.controle_agenda where id = 1 for update", nativeQuery = true)
    Integer bloquearAgenda();

    @Query("""
            select a from Agendamento a
            where a.situacao <> br.com.petshop.agendamento.model.SituacaoAgendamento.CANCELADO
            and a.inicio < :fim and a.fim > :inicio
            """)
    List<Agendamento> buscarSobrepostos(@Param("inicio") Instant inicio, @Param("fim") Instant fim);

    @Query("""
            select a from Agendamento a
            where (:situacao is null or a.situacao = :situacao)
            and (:petId is null or a.pet.id = :petId)
            and (:inicioDia is null or a.inicio >= :inicioDia)
            and (:fimDia is null or a.inicio < :fimDia)
            """)
    @EntityGraph(attributePaths = {"pet", "pet.tutor", "servico"})
    Page<Agendamento> listar(@Param("situacao") SituacaoAgendamento situacao,
            @Param("petId") UUID petId, @Param("inicioDia") Instant inicioDia,
            @Param("fimDia") Instant fimDia, Pageable pageable);
}
