package br.edu.ifpb.pweb3.turmalina.dto.expedicao;

import io.swagger.v3.oas.annotations.media.Schema;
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

@Schema(description = "Dados que substituem os da expedição; código e caverna não mudam.")
public record ExpedicaoAtualizacao(
        @Schema(description = "Título da expedição.", example = "Levantamento da fauna cavernícola")
        @NotBlank @Size(max = 150) String titulo,
        @Schema(description = "Objetivo científico.", example = "Registrar a fauna dos salões principais.")
        @NotBlank @Size(max = 2000) String objetivo,
        @Schema(description = "Início previsto.", example = "2027-03-01T07:00:00")
        @NotNull LocalDateTime inicioPrevisto,
        @Schema(description = "Término previsto, posterior ao início.", example = "2027-03-04T17:00:00")
        @NotNull LocalDateTime terminoPrevisto,
        @Schema(description = "Orçamento aprovado em reais.", example = "12500.00")
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal orcamentoAprovado,
        @Schema(description = "Limite de participantes, não inferior aos já cadastrados.", example = "5")
        @NotNull @Positive Integer maxParticipantes,
        @Schema(description = "Substitui a lista de setores; vazio retira todos.", example = "[1, 2]")
        @NotNull Set<@NotNull @Positive Long> setorIds,
        @Schema(description = "Plano de segurança, sem o arquivo do mapa.")
        @NotNull @Valid PlanoSegurancaDados planoSeguranca) {
}
