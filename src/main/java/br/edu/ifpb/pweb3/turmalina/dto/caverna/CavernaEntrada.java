package br.edu.ifpb.pweb3.turmalina.dto.caverna;

import br.edu.ifpb.pweb3.turmalina.dominio.enums.UnidadeFederativa;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Dados para criar ou atualizar uma caverna.")
public record CavernaEntrada(
        @Schema(description = "Nome oficial da caverna.", example = "Gruta da Serra Verde")
        @NotBlank @Size(max = 150) String nomeOficial,
        @Schema(description = "Código único no cadastro ambiental.", example = "CANIE-PB-000123")
        @NotBlank @Size(max = 30) String codigoCadastroAmbiental,
        @Schema(description = "Município onde fica a caverna.", example = "Cabaceiras")
        @NotBlank @Size(max = 100) String municipio,
        @Schema(description = "Unidade federativa.", example = "PB")
        @NotNull UnidadeFederativa uf,
        @Schema(description = "Coordenadas da entrada da caverna.")
        @NotNull @Valid LocalizacaoDados localizacao,
        @Schema(description = "Altitude em metros.", example = "512.40")
        @Digits(integer = 5, fraction = 2) BigDecimal altitude,
        @Schema(description = "Extensão conhecida em metros.", example = "1840.00")
        @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal extensaoConhecida) {
}
