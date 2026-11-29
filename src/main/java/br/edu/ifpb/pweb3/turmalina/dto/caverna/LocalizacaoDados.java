package br.edu.ifpb.pweb3.turmalina.dto.caverna;

import br.edu.ifpb.pweb3.turmalina.dominio.enums.DatumGeodesico;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@Schema(description = "Coordenadas geográficas.")
public record LocalizacaoDados(
        @Schema(description = "Latitude em graus decimais.", example = "-7.489512")
        @NotNull @DecimalMin("-90") @DecimalMax("90") @Digits(integer = 2, fraction = 6) BigDecimal latitude,
        @Schema(description = "Longitude em graus decimais.", example = "-36.287431")
        @NotNull @DecimalMin("-180") @DecimalMax("180") @Digits(integer = 3, fraction = 6) BigDecimal longitude,
        @Schema(description = "Datum geodésico das coordenadas.", example = "SIRGAS_2000")
        @NotNull DatumGeodesico datum) {
}
