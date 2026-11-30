package br.edu.ifpb.pweb3.turmalina.dto.expedicao;

import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoExpedicao;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "Expedição na listagem.")
public record ExpedicaoResumo(
        @Schema(description = "Identificador gerado pelo banco.", example = "1")
        Long id,
        @Schema(description = "Código único, definido na criação.", example = "EXP-2027-001")
        String codigo,
        @Schema(description = "Título da expedição.", example = "Levantamento da fauna cavernícola")
        String titulo,
        @Schema(description = "Situação da expedição.", example = "PLANEJADA")
        SituacaoExpedicao situacao,
        @Schema(description = "Início previsto.", example = "2027-03-01T07:00:00")
        LocalDateTime inicioPrevisto,
        @Schema(description = "Término previsto.", example = "2027-03-04T17:00:00")
        LocalDateTime terminoPrevisto,
        @Schema(description = "Orçamento aprovado em reais.", example = "12500.00")
        BigDecimal orcamentoAprovado,
        @Schema(description = "Identificador da caverna.", example = "1")
        Long cavernaId,
        @Schema(description = "Nome oficial da caverna.", example = "Gruta da Serra Verde")
        String cavernaNome) {
}
