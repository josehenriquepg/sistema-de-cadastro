package br.com.petshop.tutor.dto;

import java.util.UUID;
import br.com.petshop.tutor.model.Tutor;

public record TutorResposta(UUID id, String nome, String telefone, String email, String endereco, boolean ativo) {
    public static TutorResposta de(Tutor tutor) {
        return new TutorResposta(tutor.getId(), tutor.getNome(), tutor.getTelefone(),
                tutor.getEmail(), tutor.getEndereco(), tutor.isAtivo());
    }
}
