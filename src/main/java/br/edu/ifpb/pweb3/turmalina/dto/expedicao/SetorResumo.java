package br.edu.ifpb.pweb3.turmalina.dto.expedicao;

import br.edu.ifpb.pweb3.turmalina.dominio.enums.CondicaoSetor;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.NivelDificuldade;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Setor abrangido pela expedição.")
public record SetorResumo(
        @Schema(description = "Identificador gerado pelo banco.", example = "1")
        Long id,
        @Schema(description = "Denominação do setor.", example = "Salão Principal")
        String denominacao,
        @Schema(description = "Nível de dificuldade.", example = "MODERADO")
        NivelDificuldade nivelDificuldade,
        @Schema(description = "Condição atual do setor.", example = "LIBERADO")
        CondicaoSetor condicaoCorrente) {
}
