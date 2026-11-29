package br.edu.ifpb.pweb3.turmalina.dto.expedicao;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

public record ExpedicaoCriacao(
        @NotBlank @Size(max = 20) String codigo,
        @NotBlank @Size(max = 150) String titulo,
        @NotBlank @Size(max = 2000) String objetivo,
        @NotNull @Positive Long cavernaId,
        @NotNull LocalDateTime inicioPrevisto,
        @NotNull LocalDateTime terminoPrevisto,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal orcamentoAprovado,
        @NotNull @Positive Integer maxParticipantes,
        @NotNull Set<@NotNull @Positive Long> setorIds,
        @NotNull @Valid PlanoSegurancaDados planoSeguranca) {
}
