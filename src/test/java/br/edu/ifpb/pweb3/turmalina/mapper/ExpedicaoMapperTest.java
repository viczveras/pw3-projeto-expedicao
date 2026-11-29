package br.edu.ifpb.pweb3.turmalina.mapper;

import br.edu.ifpb.pweb3.turmalina.consulta.dto.ParticipanteResumo;
import br.edu.ifpb.pweb3.turmalina.dominio.AutorizacaoAmbiental;
import br.edu.ifpb.pweb3.turmalina.dominio.Caverna;
import br.edu.ifpb.pweb3.turmalina.dominio.Expedicao;
import br.edu.ifpb.pweb3.turmalina.dominio.PlanoSeguranca;
import br.edu.ifpb.pweb3.turmalina.dominio.RelatorioFinal;
import br.edu.ifpb.pweb3.turmalina.dominio.Setor;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.CondicaoSetor;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.DatumGeodesico;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.NivelDificuldade;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.PapelParticipante;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoAutorizacao;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoExpedicao;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.UnidadeFederativa;
import br.edu.ifpb.pweb3.turmalina.dominio.valor.Localizacao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoDetalhe;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoResumo;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.PlanoSegurancaDados;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.SetorResumo;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpedicaoMapperTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 10, 5, 7, 0);
    private static final LocalDateTime TERMINO = LocalDateTime.of(2026, 10, 9, 18, 0);
    private static final LocalDate HOJE = LocalDate.of(2026, 10, 1);

    private final ExpedicaoMapper mapper = new ExpedicaoMapperImpl(new CavernaMapperImpl());

    @Test
    void montaODetalheComCavernaSetoresPlanoEParticipantes() {
        Expedicao expedicao = criarExpedicao();
        ParticipanteResumo participante = new ParticipanteResumo(7L, 3L, "Ana Beatriz Lima",
                PapelParticipante.COORDENADOR, HOJE, false);

        ExpedicaoDetalhe detalhe = mapper.paraDetalhe(expedicao, List.of(participante));

        assertEquals("EXP-2026-01", detalhe.codigo());
        assertEquals("Levantamento da fauna cavernícola", detalhe.titulo());
        assertEquals("Registrar a fauna dos salões", detalhe.objetivo());
        assertEquals(SituacaoExpedicao.PLANEJADA, detalhe.situacao());
        assertFalse(detalhe.cancelamentoEmergencial());
        assertEquals(INICIO, detalhe.inicioPrevisto());
        assertEquals(TERMINO, detalhe.terminoPrevisto());
        assertEquals(new BigDecimal("12000.00"), detalhe.orcamentoAprovado());
        assertEquals(BigDecimal.ZERO, detalhe.custoRealizado());
        assertEquals(5, detalhe.maxParticipantes());
        assertEquals("Gruta de teste", detalhe.caverna().nomeOficial());
        assertEquals(List.of(participante), detalhe.participantes());
        assertEquals(new PlanoSegurancaDados("Retornar pela galeria principal", "Portaria do parque", 120,
                "83999990000", true), detalhe.planoSeguranca());
        assertFalse(detalhe.possuiRelatorioFinal());
    }

    @Test
    void ordenaOsSetoresPelaDenominacao() {
        Expedicao expedicao = criarExpedicao();
        for (String denominacao : List.of("Salão principal", "Entrada", "Galeria")) {
            expedicao.abrangerSetor(expedicao.getCaverna().adicionarSetor(new Setor(denominacao,
                    NivelDificuldade.ALTO, new BigDecimal("12.50"), BigDecimal.TEN, false)));
        }

        List<SetorResumo> setores = mapper.paraDetalhe(expedicao, List.of()).setores();

        assertEquals(List.of("Entrada", "Galeria", "Salão principal"),
                setores.stream().map(SetorResumo::denominacao).toList());
        assertEquals(NivelDificuldade.ALTO, setores.getFirst().nivelDificuldade());
        assertEquals(CondicaoSetor.EM_AVALIACAO, setores.getFirst().condicaoCorrente());
    }

    @Test
    void mantemColecoesVaziasNoDetalhe() {
        ExpedicaoDetalhe detalhe = mapper.paraDetalhe(criarExpedicao(), List.of());

        assertEquals(List.of(), detalhe.setores());
        assertEquals(List.of(), detalhe.participantes());
    }

    @Test
    void informaQuandoHaRelatorioFinal() {
        Expedicao expedicao = criarExpedicao();
        expedicao.registrarAutorizacao(new AutorizacaoAmbiental("AUT-1", "ICMBio", HOJE, HOJE.plusMonths(3),
                SituacaoAutorizacao.VIGENTE, new byte[]{1}));
        expedicao.autorizar(HOJE);
        expedicao.iniciar();
        expedicao.concluir(new BigDecimal("8750.40"));
        expedicao.anexarRelatorioFinal(new RelatorioFinal("Relatório final", "Resumo", HOJE, 42, new byte[]{1}));

        ExpedicaoDetalhe detalhe = mapper.paraDetalhe(expedicao, List.of());

        assertTrue(detalhe.possuiRelatorioFinal());
        assertEquals(SituacaoExpedicao.CONCLUIDA, detalhe.situacao());
        assertEquals(new BigDecimal("8750.40"), detalhe.custoRealizado());
    }

    @Test
    void montaOResumoComONomeDaCaverna() {
        ExpedicaoResumo resumo = mapper.paraResumo(criarExpedicao());

        assertEquals(new ExpedicaoResumo(null, "EXP-2026-01", "Levantamento da fauna cavernícola",
                SituacaoExpedicao.PLANEJADA, INICIO, TERMINO, new BigDecimal("12000.00"), null, "Gruta de teste"),
                resumo);
    }

    private Expedicao criarExpedicao() {
        Caverna caverna = new Caverna("Gruta de teste", "CAV-001", "Cabaceiras", UnidadeFederativa.PB,
                new Localizacao(new BigDecimal("-7.489512"), new BigDecimal("-36.287431"), DatumGeodesico.SIRGAS_2000));
        return new Expedicao("EXP-2026-01", "Levantamento da fauna cavernícola", "Registrar a fauna dos salões",
                caverna, INICIO, TERMINO, new BigDecimal("12000.00"), 5,
                new PlanoSeguranca("Retornar pela galeria principal", "Portaria do parque", 120, "83999990000", true));
    }
}
