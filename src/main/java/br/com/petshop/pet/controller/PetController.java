package br.com.petshop.pet.controller;

import java.net.URI;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import br.com.petshop.compartilhado.dto.PaginaResposta;
import br.com.petshop.pet.dto.*;
import br.com.petshop.pet.service.PetService;

@RestController
@RequestMapping("/api/v1/pets")
@Tag(name = "pets")
public class PetController {
    private final PetService service;
    public PetController(PetService service) { this.service = service; }

    @PostMapping
    @Operation(summary = "Cadastrar pet")
    public ResponseEntity<PetResposta> criar(@Valid @RequestBody PetRequisicao dados) {
        var resposta = service.criar(dados);
        return ResponseEntity.created(URI.create("/api/v1/pets/" + resposta.id())).body(resposta);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar pet, inclusive inativo")
    public PetResposta buscar(@PathVariable UUID id) { return service.buscar(id); }

    @GetMapping
    @Operation(summary = "Listar pets; sem filtro ativo inclui ativos e inativos")
    public PaginaResposta<PetResposta> listar(
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(required = false) UUID tutorId,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamanho) {
        return service.listar(ativo, tutorId, pagina, tamanho);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar dados de pet")
    public PetResposta atualizar(@PathVariable UUID id, @Valid @RequestBody PetRequisicao dados) {
        return service.atualizar(id, dados);
    }

    @PatchMapping("/{id}/desativar")
    @Operation(summary = "Desativar pet preservando histórico e vínculos")
    public ResponseEntity<Void> desativar(@PathVariable UUID id) {
        service.desativar(id);
        return ResponseEntity.noContent().build();
    }
}
