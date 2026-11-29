package br.edu.ifpb.pweb3.turmalina.dto.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginEntrada(
        @NotBlank(message = "O login é obrigatório.")
        String login,

        @NotBlank(message = "A senha é obrigatória.")
        String senha) {
}