package br.com.petshop.tutor.controller;

import java.net.URI;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import br.com.petshop.compartilhado.dto.PaginaResposta;
import br.com.petshop.tutor.dto.*;
import br.com.petshop.tutor.service.TutorService;

@RestController
@RequestMapping("/api/v1/tutores")
@Tag(name = "tutores")
public class TutorController {
    private final TutorService service;
    public TutorController(TutorService service) { this.service = service; }

    @PostMapping
    @Operation(summary = "Cadastrar tutor")
    public ResponseEntity<TutorResposta> criar(@Valid @RequestBody TutorRequisicao dados) {
        var resposta = service.criar(dados);
        return ResponseEntity.created(URI.create("/api/v1/tutores/" + resposta.id())).body(resposta);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar tutor, inclusive inativo")
    public TutorResposta buscar(@PathVariable UUID id) { return service.buscar(id); }

    @GetMapping
    @Operation(summary = "Listar tutores; sem filtro ativo inclui ativos e inativos")
    public PaginaResposta<TutorResposta> listar(
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamanho) {
        return service.listar(ativo, pagina, tamanho);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar dados de tutor")
    public TutorResposta atualizar(@PathVariable UUID id, @Valid @RequestBody TutorRequisicao dados) {
        return service.atualizar(id, dados);
    }

    @PatchMapping("/{id}/desativar")
    @Operation(summary = "Desativar tutor preservando histórico e vínculos")
    public ResponseEntity<Void> desativar(@PathVariable UUID id) {
        service.desativar(id);
        return ResponseEntity.noContent().build();
    }
}
