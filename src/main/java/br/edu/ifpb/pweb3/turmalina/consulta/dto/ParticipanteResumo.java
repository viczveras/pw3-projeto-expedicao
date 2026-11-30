package br.edu.ifpb.pweb3.turmalina.consulta.dto;

import br.edu.ifpb.pweb3.turmalina.dominio.enums.PapelParticipante;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Participante da expedição.")
public record ParticipanteResumo(
        @Schema(description = "Identificador da participação.", example = "1")
        Long participacaoId,
        @Schema(description = "Identificador da pessoa.", example = "1")
        Long pessoaId,
        @Schema(description = "Nome da pessoa.", example = "Ana Beatriz Lima")
        String nome,
        @Schema(description = "Papel na expedição.", example = "COORDENADOR")
        PapelParticipante papel,
        @Schema(description = "Data da confirmação; nula se ainda não confirmada.", example = "2026-08-01")
        LocalDate dataConfirmacao,
        @Schema(description = "Indica se a presença foi confirmada.", example = "true")
        boolean presencaConfirmada) {
}
