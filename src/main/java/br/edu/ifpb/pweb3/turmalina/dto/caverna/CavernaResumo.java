package br.edu.ifpb.pweb3.turmalina.dto.caverna;

import br.edu.ifpb.pweb3.turmalina.dominio.enums.UnidadeFederativa;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Caverna na listagem.")
public record CavernaResumo(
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
        @Schema(description = "Indica se o acesso está permitido.", example = "true")
        boolean acessoPermitido) {
}
