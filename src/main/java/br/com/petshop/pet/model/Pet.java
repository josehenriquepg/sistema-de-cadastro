package br.com.petshop.pet.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import jakarta.persistence.*;
import br.com.petshop.pet.dto.PetRequisicao;
import br.com.petshop.tutor.model.Tutor;

@Entity
@Table(name = "pets", schema = "petshop")
public class Pet {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, length = 120)
    private String nome;
    @Column(nullable = false, length = 60)
    private String especie;
    @Column(length = 120)
    private String raca;
    private LocalDate dataNascimento;
    @Column(precision = 8, scale = 3)
    private BigDecimal peso;
    @Column(length = 2000)
    private String observacoes;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tutor_id", nullable = false)
    private Tutor tutor;
    @Column(nullable = false)
    private boolean ativo = true;
    @Version
    private long versao;

    protected Pet() { }
    public Pet(PetRequisicao dados, Tutor tutor) { atualizar(dados, tutor); }
    public void atualizar(PetRequisicao dados, Tutor tutor) {
        nome = dados.nome();
        especie = dados.especie();
        raca = dados.raca();
        dataNascimento = dados.dataNascimento();
        peso = dados.peso();
        observacoes = dados.observacoes();
        this.tutor = tutor;
    }
    public void desativar() { ativo = false; }
    public UUID getId() { return id; }
    public String getNome() { return nome; }
    public String getEspecie() { return especie; }
    public String getRaca() { return raca; }
    public LocalDate getDataNascimento() { return dataNascimento; }
    public BigDecimal getPeso() { return peso; }
    public String getObservacoes() { return observacoes; }
    public Tutor getTutor() { return tutor; }
    public boolean isAtivo() { return ativo; }
}
