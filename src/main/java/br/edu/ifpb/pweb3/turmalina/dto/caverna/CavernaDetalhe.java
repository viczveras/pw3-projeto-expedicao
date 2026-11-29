package br.edu.ifpb.pweb3.turmalina.dto.caverna;

import br.edu.ifpb.pweb3.turmalina.dominio.enums.UnidadeFederativa;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Dados completos de uma caverna.")
public record CavernaDetalhe(
        @Schema(description = "Identificador gerado pelo banco.", example = "1")
        Long id,
        @Schema(description = "Nome oficial da caverna.", example = "Gruta da Serra Verde")
        String nomeOficial,
        @Schema(description = "Código único no cadastro ambiental.", example = "CANIE-PB-000123")
        String codigoCadastroAmbiental,
        @Schema(description = "Município onde fica a caverna.", example = "Cabaceiras")
        String municipio,
        @Schema(description = "Unidade federativa.", example = "PB")
        UnidadeFederativa uf,
        @Schema(description = "Coordenadas da entrada da caverna.")
        LocalizacaoDados localizacao,
        @Schema(description = "Altitude em metros.", example = "512.40")
        BigDecimal altitude,
        @Schema(description = "Extensão conhecida em metros.", example = "1840.00")
        BigDecimal extensaoConhecida,
        @Schema(description = "Data da última inspeção; nula se nunca inspecionada.", example = "2026-09-27")
        LocalDate dataUltimaInspecao,
        @Schema(description = "Indica se o acesso está permitido.", example = "true")
        boolean acessoPermitido) {
}
