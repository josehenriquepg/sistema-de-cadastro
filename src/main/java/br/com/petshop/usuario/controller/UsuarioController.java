package br.com.petshop.usuario.controller;

import java.net.URI;
import java.security.Principal;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import br.com.petshop.compartilhado.dto.PaginaResposta;
import br.com.petshop.usuario.dto.*;
import br.com.petshop.usuario.service.UsuarioService;

@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "usuários — ADMIN")
public class UsuarioController {
    private final UsuarioService service;
    public UsuarioController(UsuarioService service) { this.service = service; }
    @PostMapping
    public ResponseEntity<UsuarioResposta> criar(@Valid @RequestBody UsuarioRequisicao dados) {
        var resposta = service.criar(dados);
        return ResponseEntity.created(URI.create("/api/v1/usuarios/" + resposta.id())).body(resposta);
    }
    @GetMapping("/{id}")
    public UsuarioResposta buscar(@PathVariable UUID id) { return service.buscar(id); }
    @PutMapping("/{id}")
    public UsuarioResposta atualizar(@PathVariable UUID id, Principal principal,
            @Valid @RequestBody UsuarioAtualizacaoRequisicao dados) {
        return service.atualizar(id, UUID.fromString(principal.getName()), dados);
    }
    @GetMapping
    public PaginaResposta<UsuarioResposta> listar(@RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamanho) {
        return service.listar(pagina, tamanho);
    }
    @PatchMapping("/{id}/desativar")
    public ResponseEntity<Void> desativar(@PathVariable UUID id, Principal principal) {
        service.desativar(id, UUID.fromString(principal.getName()));
        return ResponseEntity.noContent().build();
    }
}
