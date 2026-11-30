package br.edu.ifpb.pweb3.turmalina.dto.expedicao;

import br.edu.ifpb.pweb3.turmalina.consulta.dto.ParticipanteResumo;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoExpedicao;
import br.edu.ifpb.pweb3.turmalina.dto.caverna.CavernaResumo;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Dados completos de uma expedição, sem os arquivos binários.")
public record ExpedicaoDetalhe(
        @Schema(description = "Identificador gerado pelo banco.", example = "1")
        Long id,
        @Schema(description = "Código único, definido na criação.", example = "EXP-2027-001")
        String codigo,
        @Schema(description = "Título da expedição.", example = "Levantamento da fauna cavernícola")
        String titulo,
        @Schema(description = "Objetivo científico.", example = "Registrar a fauna dos salões principais.")
        String objetivo,
        @Schema(description = "Situação da expedição.", example = "PLANEJADA")
        SituacaoExpedicao situacao,
        @Schema(description = "Indica se o cancelamento foi emergencial.", example = "false")
        boolean cancelamentoEmergencial,
        @Schema(description = "Início previsto.", example = "2027-03-01T07:00:00")
        LocalDateTime inicioPrevisto,
        @Schema(description = "Término previsto.", example = "2027-03-04T17:00:00")
        LocalDateTime terminoPrevisto,
        @Schema(description = "Orçamento aprovado em reais.", example = "12500.00")
        BigDecimal orcamentoAprovado,
        @Schema(description = "Custo realizado em reais, informado na conclusão.", example = "0.00")
        BigDecimal custoRealizado,
        @Schema(description = "Limite de participantes.", example = "5")
        int maxParticipantes,
        @Schema(description = "Caverna da expedição.")
        CavernaResumo caverna,
        @Schema(description = "Setores abrangidos, por denominação.")
        List<SetorResumo> setores,
        @Schema(description = "Plano de segurança, sem o arquivo do mapa.")
        PlanoSegurancaDados planoSeguranca,
        @Schema(description = "Participantes e seus papéis.")
        List<ParticipanteResumo> participantes,
        @Schema(description = "Indica se o relatório final foi anexado.", example = "false")
        boolean possuiRelatorioFinal) {
}
