package br.com.petshop.servico.controller;

import java.net.URI;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import br.com.petshop.compartilhado.dto.PaginaResposta;
import br.com.petshop.servico.dto.*;
import br.com.petshop.servico.service.ServicoService;

@RestController
@RequestMapping("/api/v1/servicos")
@Tag(name = "serviços")
public class ServicoController {
    private final ServicoService service;
    public ServicoController(ServicoService service) { this.service = service; }
    @PostMapping
    @Operation(summary = "Cadastrar serviço")
    public ResponseEntity<ServicoResposta> criar(@Valid @RequestBody ServicoRequisicao dados) {
        var resposta = service.criar(dados);
        return ResponseEntity.created(URI.create("/api/v1/servicos/" + resposta.id())).body(resposta);
    }
    @GetMapping("/{id}")
    public ServicoResposta buscar(@PathVariable UUID id) { return service.buscar(id); }
    @GetMapping
    public PaginaResposta<ServicoResposta> listar(@RequestParam(required = false) Boolean ativo,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamanho) {
        return service.listar(ativo, pagina, tamanho);
    }
    @PutMapping("/{id}")
    @Operation(summary = "Atualizar serviço sem alterar agendamentos existentes")
    public ServicoResposta atualizar(@PathVariable UUID id, @Valid @RequestBody ServicoRequisicao dados) {
        return service.atualizar(id, dados);
    }
    @PatchMapping("/{id}/desativar")
    public ResponseEntity<Void> desativar(@PathVariable UUID id) {
        service.desativar(id);
        return ResponseEntity.noContent().build();
    }
}
