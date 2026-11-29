package br.edu.ifpb.pweb3.turmalina.dto.expedicao;

import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoExpedicao;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpedicaoFiltro(
        SituacaoExpedicao situacao,
        LocalDate inicioDe,
        LocalDate inicioAte,
        Long cavernaId,
        BigDecimal orcamentoMinimo,
        Long participanteId,
        String participanteNome) {

    public ExpedicaoFiltro {
        participanteNome = participanteNome == null || participanteNome.isBlank() ? null : participanteNome.strip();
    }

    public boolean porParticipante() {
        return participanteId != null || participanteNome != null;
    }
}
