package br.com.petshop.tutor.model;

import java.util.UUID;
import jakarta.persistence.*;
import br.com.petshop.tutor.dto.TutorRequisicao;

@Entity
@Table(name = "tutores", schema = "petshop")
public class Tutor {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, length = 120)
    private String nome;
    @Column(nullable = false, length = 30)
    private String telefone;
    @Column(nullable = false, length = 254)
    private String email;
    @Column(nullable = false, length = 500)
    private String endereco;
    @Column(nullable = false)
    private boolean ativo = true;
    @Version
    private long versao;

    protected Tutor() { }
    public Tutor(TutorRequisicao dados) { atualizar(dados); }
    public void atualizar(TutorRequisicao dados) {
        nome = dados.nome();
        telefone = dados.telefone();
        email = dados.email();
        endereco = dados.endereco();
    }
    public void desativar() { ativo = false; }
    public UUID getId() { return id; }
    public String getNome() { return nome; }
    public String getTelefone() { return telefone; }
    public String getEmail() { return email; }
    public String getEndereco() { return endereco; }
    public boolean isAtivo() { return ativo; }
}
