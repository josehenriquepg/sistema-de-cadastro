package br.com.petshop.usuario.service;

import java.util.UUID;
import jakarta.validation.Validator;
import org.springframework.core.env.Environment;
import org.springframework.data.domain.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.petshop.compartilhado.dto.PaginaResposta;
import br.com.petshop.compartilhado.erro.*;
import br.com.petshop.usuario.dto.*;
import br.com.petshop.usuario.model.*;
import br.com.petshop.usuario.repository.UsuarioRepository;

@Service
@Transactional(readOnly = true)
public class UsuarioService {
    private final UsuarioRepository repository;
    private final PasswordEncoder senhas;
    public UsuarioService(UsuarioRepository repository, PasswordEncoder senhas) {
        this.repository = repository;
        this.senhas = senhas;
    }
    @Transactional
    public UsuarioResposta criar(UsuarioRequisicao dados) {
        bloquearCadastro();
        if (repository.existsByEmail(dados.email())) {
            throw new ConflitoException("Já existe usuário com esse e-mail.");
        }
        return UsuarioResposta.de(repository.save(new Usuario(dados, senhas.encode(dados.senha()))));
    }
    public PaginaResposta<UsuarioResposta> listar(int pagina, int tamanho) {
        return PaginaResposta.de(repository.findAll(PageRequest.of(pagina, tamanho, Sort.by("id")))
                .map(UsuarioResposta::de));
    }
    public UsuarioResposta buscar(UUID id) {
        return UsuarioResposta.de(repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado.")));
    }
    @Transactional
    public void desativar(UUID id, UUID solicitante) {
        bloquearCadastro();
        if (id.equals(solicitante)) { throw new ConflitoException("Não é possível desativar seu próprio acesso."); }
        var usuario = repository.buscarParaAlteracao(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        if (!usuario.isAtivo()) { return; }
        if (usuario.getPerfil() == Perfil.ADMIN && repository.countByPerfilAndAtivoTrue(Perfil.ADMIN) <= 1) {
            throw new ConflitoException("O sistema deve manter um administrador ativo.");
        }
        usuario.desativar();
    }
    @Transactional
    public void inicializarAdministrador(Environment ambiente, Validator validator) {
        bloquearCadastro();
        if (repository.count() != 0) { return; }
        var dados = new UsuarioRequisicao(ambiente.getProperty("ADMIN_NOME"),
                ambiente.getProperty("ADMIN_EMAIL"), ambiente.getProperty("ADMIN_SENHA"), Perfil.ADMIN);
        if (!validator.validate(dados).isEmpty()) {
            throw new IllegalStateException("Banco sem usuários: configure ADMIN_NOME, ADMIN_EMAIL e ADMIN_SENHA (12 a 128 caracteres).");
        }
        repository.save(new Usuario(dados, senhas.encode(dados.senha())));
    }
    private void bloquearCadastro() {
        if (repository.bloquearCadastro() == null) {
            throw new IllegalStateException("Controle de usuários não inicializado.");
        }
    }
}
