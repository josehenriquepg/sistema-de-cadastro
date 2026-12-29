package br.com.petshop.usuario.model;

import java.util.UUID;
import jakarta.persistence.*;
import br.com.petshop.usuario.dto.UsuarioRequisicao;
import br.com.petshop.usuario.dto.UsuarioAtualizacaoRequisicao;

@Entity
@Table(name = "usuarios", schema = "petshop")
public class Usuario {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, length = 120)
    private String nome;
    @Column(nullable = false, unique = true, length = 254)
    private String email;
    @Column(nullable = false, length = 255)
    private String senhaHash;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Perfil perfil;
    @Column(nullable = false)
    private boolean ativo = true;
    @Column(nullable = false)
    private long versaoToken;
    @Version
    private long versao;

    protected Usuario() { }
    public Usuario(UsuarioRequisicao dados, String senhaHash) {
        nome = dados.nome();
        email = dados.email();
        perfil = dados.perfil();
        this.senhaHash = senhaHash;
    }
    public void revogarTokens() { versaoToken++; }
    public void atualizar(UsuarioAtualizacaoRequisicao dados) {
        nome = dados.nome(); email = dados.email(); perfil = dados.perfil(); revogarTokens();
    }
    public void alterarSenha(String hash) { senhaHash = hash; revogarTokens(); }
    public void desativar() { ativo = false; revogarTokens(); }
    public UUID getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getSenhaHash() { return senhaHash; }
    public Perfil getPerfil() { return perfil; }
    public boolean isAtivo() { return ativo; }
    public long getVersaoToken() { return versaoToken; }
}
