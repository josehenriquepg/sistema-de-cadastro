package br.com.petshop.seguranca.dto;

import java.time.Instant;

public record TokenResposta(String token, String tipo, Instant expiraEm) {
    @Override public String toString() { return "TokenResposta[token protegido]"; }
}
