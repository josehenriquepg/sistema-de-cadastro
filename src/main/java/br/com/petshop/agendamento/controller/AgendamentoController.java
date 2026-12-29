package br.com.petshop.agendamento.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import br.com.petshop.agendamento.dto.*;
import br.com.petshop.agendamento.model.SituacaoAgendamento;
import br.com.petshop.agendamento.service.AgendamentoService;
import br.com.petshop.compartilhado.dto.PaginaResposta;

@RestController
@RequestMapping("/api/v1/agendamentos")
@Tag(name = "agendamentos")
public class AgendamentoController {
    private final AgendamentoService service;
    public AgendamentoController(AgendamentoService service) { this.service = service; }
    @PostMapping
    @Operation(summary = "Agendar respeitando duração, capacidade e disponibilidade do pet")
    public ResponseEntity<AgendamentoResposta> criar(@Valid @RequestBody AgendamentoRequisicao dados) {
        var resposta = service.criar(dados);
        return ResponseEntity.created(URI.create("/api/v1/agendamentos/" + resposta.id())).body(resposta);
    }
    @GetMapping("/{id}")
    public AgendamentoResposta buscar(@PathVariable UUID id) { return service.buscar(id); }
    @GetMapping
    public PaginaResposta<AgendamentoResposta> listar(
            @RequestParam(required = false) SituacaoAgendamento situacao,
            @RequestParam(required = false) UUID petId,
            @RequestParam(required = false) LocalDate data,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamanho) {
        return service.listar(situacao, petId, data, pagina, tamanho);
    }
    @PatchMapping("/{id}/reagendar")
    @Operation(summary = "Reagendar preservando valor e duração contratados")
    public AgendamentoResposta reagendar(@PathVariable UUID id, @Valid @RequestBody ReagendamentoRequisicao dados) {
        return service.reagendar(id, dados);
    }
    @PatchMapping("/{id}/cancelar")
    public AgendamentoResposta cancelar(@PathVariable UUID id) { return service.cancelar(id); }
    @PatchMapping("/{id}/concluir")
    public AgendamentoResposta concluir(@PathVariable UUID id) { return service.concluir(id); }
}
