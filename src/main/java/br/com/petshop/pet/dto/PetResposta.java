package br.com.petshop.pet.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import br.com.petshop.pet.model.Pet;

public record PetResposta(UUID id, String nome, String especie, String raca, LocalDate dataNascimento,
        BigDecimal peso, String observacoes, UUID tutorId, boolean ativo, String tutorNome) {
    public static PetResposta de(Pet pet) {
        return new PetResposta(pet.getId(), pet.getNome(), pet.getEspecie(), pet.getRaca(),
                pet.getDataNascimento(), pet.getPeso(), pet.getObservacoes(), pet.getTutor().getId(), pet.isAtivo(),
                pet.getTutor().getNome());
    }
}
