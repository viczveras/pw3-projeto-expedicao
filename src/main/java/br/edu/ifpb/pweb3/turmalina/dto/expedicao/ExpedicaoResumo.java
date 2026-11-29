package br.edu.ifpb.pweb3.turmalina.dto.expedicao;

import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoExpedicao;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ExpedicaoResumo(
        Long id,
        String codigo,
        String titulo,
        SituacaoExpedicao situacao,
        LocalDateTime inicioPrevisto,
        LocalDateTime terminoPrevisto,
        BigDecimal orcamentoAprovado,
        Long cavernaId,
        String cavernaNome) {
}
