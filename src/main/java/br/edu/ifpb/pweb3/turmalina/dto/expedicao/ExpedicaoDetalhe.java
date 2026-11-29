package br.edu.ifpb.pweb3.turmalina.dto.expedicao;

import br.edu.ifpb.pweb3.turmalina.consulta.dto.ParticipanteResumo;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoExpedicao;
import br.edu.ifpb.pweb3.turmalina.dto.caverna.CavernaResumo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ExpedicaoDetalhe(
        Long id,
        String codigo,
        String titulo,
        String objetivo,
        SituacaoExpedicao situacao,
        boolean cancelamentoEmergencial,
        LocalDateTime inicioPrevisto,
        LocalDateTime terminoPrevisto,
        BigDecimal orcamentoAprovado,
        BigDecimal custoRealizado,
        int maxParticipantes,
        CavernaResumo caverna,
        List<SetorResumo> setores,
        PlanoSegurancaDados planoSeguranca,
        List<ParticipanteResumo> participantes,
        boolean possuiRelatorioFinal) {
}
