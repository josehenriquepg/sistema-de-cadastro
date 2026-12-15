package br.com.petshop.seguranca.controller;

import java.security.Principal;
import java.util.UUID;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import br.com.petshop.seguranca.dto.*;
import br.com.petshop.seguranca.service.AutenticacaoService;
import br.com.petshop.usuario.dto.UsuarioResposta;

@RestController
@RequestMapping("/api/v1/autenticacao")
@Tag(name = "autenticação")
public class AutenticacaoController {
    private final AutenticacaoService service;
    public AutenticacaoController(AutenticacaoService service) { this.service = service; }
    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Obter JWT com e-mail e senha")
    public ResponseEntity<TokenResposta> login(@Valid @RequestBody LoginRequisicao dados) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.login(dados));
    }
    @GetMapping("/me")
    public UsuarioResposta consultar(Principal principal) { return service.consultar(id(principal)); }
    @PatchMapping("/senha")
    @Operation(summary = "Alterar a própria senha e revogar todos os tokens anteriores")
    public ResponseEntity<Void> alterarSenha(Principal principal, @Valid @RequestBody SenhaRequisicao dados) {
        service.alterarSenha(id(principal), dados);
        return ResponseEntity.noContent().build();
    }
    @PostMapping("/sair")
    @Operation(summary = "Revogar todos os tokens do usuário")
    public ResponseEntity<Void> sair(Principal principal) {
        service.sair(id(principal));
        return ResponseEntity.noContent().build();
    }
    private UUID id(Principal principal) { return UUID.fromString(principal.getName()); }
}
