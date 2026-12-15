package br.com.petshop.servico.model;

import java.math.BigDecimal;
import java.util.UUID;
import jakarta.persistence.*;
import br.com.petshop.servico.dto.ServicoRequisicao;

@Entity
@Table(name = "servicos", schema = "petshop")
public class Servico {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, length = 120)
    private String nome;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal preco;
    @Column(nullable = false)
    private int duracaoMinutos;
    @Column(nullable = false)
    private boolean ativo = true;
    @Version
    private long versao;

    protected Servico() { }
    public Servico(ServicoRequisicao dados) { atualizar(dados); }
    public void atualizar(ServicoRequisicao dados) {
        nome = dados.nome();
        preco = dados.preco();
        duracaoMinutos = dados.duracaoMinutos();
    }
    public void desativar() { ativo = false; }
    public UUID getId() { return id; }
    public String getNome() { return nome; }
    public BigDecimal getPreco() { return preco; }
    public int getDuracaoMinutos() { return duracaoMinutos; }
    public boolean isAtivo() { return ativo; }
}
