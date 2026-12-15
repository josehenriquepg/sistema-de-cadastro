package br.com.petshop.usuario.dto;

import java.util.UUID;
import br.com.petshop.usuario.model.*;

public record UsuarioResposta(UUID id, String nome, String email, Perfil perfil, boolean ativo) {
    public static UsuarioResposta de(Usuario u) {
        return new UsuarioResposta(u.getId(), u.getNome(), u.getEmail(), u.getPerfil(), u.isAtivo());
    }
}
