package br.com.petshop.agendamento.service;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import br.com.petshop.agendamento.configuracao.AgendaProperties;
import br.com.petshop.agendamento.dto.*;
import br.com.petshop.agendamento.model.*;
import br.com.petshop.agendamento.repository.AgendamentoRepository;
import br.com.petshop.compartilhado.dto.PaginaResposta;
import br.com.petshop.compartilhado.erro.*;
import br.com.petshop.pet.model.Pet;
import br.com.petshop.pet.repository.PetRepository;
import br.com.petshop.servico.model.Servico;
import br.com.petshop.servico.repository.ServicoRepository;
import br.com.petshop.tutor.repository.TutorRepository;

@Service
@Transactional(readOnly = true)
public class AgendamentoService {
    private final AgendamentoRepository repository;
    private final PetRepository pets;
    private final TutorRepository tutores;
    private final ServicoRepository servicos;
    private final AgendaProperties configuracao;
    private final Clock relogio;

    public AgendamentoService(AgendamentoRepository repository, PetRepository pets, TutorRepository tutores,
            ServicoRepository servicos, AgendaProperties configuracao, Clock relogio) {
        this.repository = repository;
        this.pets = pets;
        this.tutores = tutores;
        this.servicos = servicos;
        this.configuracao = configuracao;
        this.relogio = relogio;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AgendamentoResposta criar(AgendamentoRequisicao dados) {
        bloquear();
        var pet = petAtivo(dados.petId());
        var servico = servicoAtivo(dados.servicoId());
        var inicio = validarData(dados.dataHora());
        var fim = inicio.plus(servico.getDuracaoMinutos(), ChronoUnit.MINUTES);
        validarDisponibilidade(pet.getId(), inicio, fim, null);
        var valor = dados.valorCobrado() == null ? servico.getPreco() : dados.valorCobrado();
        return AgendamentoResposta.de(repository.save(new Agendamento(pet, servico, inicio, valor)));
    }

    public AgendamentoResposta buscar(UUID id) { return AgendamentoResposta.de(encontrar(id)); }

    public PaginaResposta<AgendamentoResposta> listar(SituacaoAgendamento situacao, UUID petId, LocalDate data, int pagina, int tamanho) {
        var zona = ZoneId.of("America/Sao_Paulo");
        var inicio = data == null ? null : data.atStartOfDay(zona).toInstant();
        var fim = data == null ? null : data.plusDays(1).atStartOfDay(zona).toInstant();
        Specification<Agendamento> filtro = (root, query, cb) -> {
            var filtros = new ArrayList<jakarta.persistence.criteria.Predicate>();
            if (situacao != null) filtros.add(cb.equal(root.get("situacao"), situacao));
            if (petId != null) filtros.add(cb.equal(root.get("pet").get("id"), petId));
            if (inicio != null) filtros.add(cb.greaterThanOrEqualTo(root.get("inicio"), inicio));
            if (fim != null) filtros.add(cb.lessThan(root.get("inicio"), fim));
            return cb.and(filtros.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        return PaginaResposta.de(repository.findAll(filtro,
                PageRequest.of(pagina, tamanho, Sort.by("inicio", "id"))).map(AgendamentoResposta::de));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AgendamentoResposta reagendar(UUID id, ReagendamentoRequisicao dados) {
        bloquear();
        var agendamento = encontrar(id);
        exigirAgendado(agendamento);
        petAtivo(agendamento.getPet().getId());
        servicoAtivo(agendamento.getServico().getId());
        var inicio = validarData(dados.dataHora());
        var fim = inicio.plus(agendamento.getDuracaoMinutos(), ChronoUnit.MINUTES);
        validarDisponibilidade(agendamento.getPet().getId(), inicio, fim, id);
        agendamento.reagendar(inicio);
        return AgendamentoResposta.de(agendamento);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AgendamentoResposta cancelar(UUID id) {
        bloquear();
        var agendamento = encontrar(id);
        if (agendamento.getSituacao() != SituacaoAgendamento.CANCELADO) {
            exigirAgendado(agendamento);
            agendamento.cancelar();
        }
        return AgendamentoResposta.de(agendamento);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AgendamentoResposta concluir(UUID id) {
        bloquear();
        var agendamento = encontrar(id);
        if (agendamento.getSituacao() != SituacaoAgendamento.CONCLUIDO) {
            exigirAgendado(agendamento);
            if (agendamento.getInicio().isAfter(relogio.instant())) {
                throw new ConflitoException("Não é possível concluir antes do início do atendimento.");
            }
            agendamento.concluir();
        }
        return AgendamentoResposta.de(agendamento);
    }

    private void bloquear() {
        if (repository.bloquearAgenda() == null) {
            throw new IllegalStateException("Controle da agenda não inicializado.");
        }
    }
    private Instant validarData(OffsetDateTime data) {
        // PostgreSQL armazena microssegundos; comparar na mesma precisão evita arredondamentos.
        var inicio = data.toInstant().truncatedTo(ChronoUnit.MICROS);
        if (!inicio.isAfter(relogio.instant())) {
            throw new ConflitoException("O agendamento deve estar no futuro.");
        }
        if (data.getYear() < 1 || data.getYear() > 9999) {
            throw new ConflitoException("Informe uma data entre os anos 1 e 9999.");
        }
        return inicio;
    }
    private Pet petAtivo(UUID id) {
        var pet = pets.buscarParaAlteracao(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pet não encontrado."));
        var tutor = tutores.buscarParaAlteracao(pet.getTutor().getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Tutor não encontrado."));
        if (!pet.isAtivo() || !tutor.isAtivo()) {
            throw new ConflitoException("Pet e tutor devem estar ativos para agendar.");
        }
        return pet;
    }
    private Servico servicoAtivo(UUID id) {
        var servico = servicos.buscarParaAlteracao(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Serviço não encontrado."));
        if (!servico.isAtivo()) { throw new ConflitoException("O serviço está inativo."); }
        return servico;
    }
    private Agendamento encontrar(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado."));
    }
    private void exigirAgendado(Agendamento agendamento) {
        if (agendamento.getSituacao() != SituacaoAgendamento.AGENDADO) {
            throw new ConflitoException("Somente agendamentos com situação AGENDADO podem ser alterados.");
        }
    }
    private void validarDisponibilidade(UUID petId, Instant inicio, Instant fim, UUID ignorarId) {
        var eventos = new TreeMap<Instant, Integer>();
        for (var existente : repository.buscarSobrepostos(inicio, fim)) {
            if (existente.getId().equals(ignorarId)) { continue; }
            if (existente.getPet().getId().equals(petId)) {
                throw new ConflitoException("O pet já possui atendimento nesse intervalo.");
            }
            var entrada = existente.getInicio().isBefore(inicio) ? inicio : existente.getInicio();
            var saida = existente.getFim().isAfter(fim) ? fim : existente.getFim();
            eventos.merge(entrada, 1, Integer::sum);
            eventos.merge(saida, -1, Integer::sum);
        }
        // Conta o pico real em cada instante, não apenas quantos registros cruzam o intervalo.
        int ocupacao = 1;
        for (int variacao : eventos.values()) {
            ocupacao += variacao;
            if (ocupacao > configuracao.capacidadeSimultanea()) {
                throw new ConflitoException("Capacidade simultânea da agenda esgotada nesse intervalo.");
            }
        }
    }
}
