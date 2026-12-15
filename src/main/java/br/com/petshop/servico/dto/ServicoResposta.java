package br.com.petshop.servico.dto;

import java.math.BigDecimal;
import java.util.UUID;
import br.com.petshop.servico.model.Servico;

public record ServicoResposta(UUID id, String nome, BigDecimal preco, int duracaoMinutos, boolean ativo) {
    public static ServicoResposta de(Servico s) {
        return new ServicoResposta(s.getId(), s.getNome(), s.getPreco(), s.getDuracaoMinutos(), s.isAtivo());
    }
}
