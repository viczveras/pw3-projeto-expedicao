package br.edu.ifpb.pweb3.turmalina.app;

import br.edu.ifpb.pweb3.turmalina.dominio.AutorizacaoAmbiental;
import br.edu.ifpb.pweb3.turmalina.dominio.Caverna;
import br.edu.ifpb.pweb3.turmalina.dominio.Expedicao;
import br.edu.ifpb.pweb3.turmalina.dominio.Pesquisador;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.PapelParticipante;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoAutorizacao;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoExpedicao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoFiltro;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpedicaoCriteriaIT extends IntegracaoPostgres {

    private static final Pageable PAGINA = PageRequest.of(0, 20, Sort.by("inicioPrevisto"));

    private final Map<Long, String> nomes = new HashMap<>();
    private Long alfa;
    private Long beta;
    private Long vazia;
    private Long ana;
    private Long caio;

    @BeforeAll
    void criarCenario() {
        transacao(em -> {
            Caverna cavernaAlfa = CenarioExpedicao.caverna(em, "Gruta Alfa");
            Caverna cavernaBeta = CenarioExpedicao.caverna(em, "Furna Beta");
            Caverna cavernaVazia = CenarioExpedicao.caverna(em, "Lapa Vazia");
            Pesquisador pessoaAna = CenarioExpedicao.pesquisador(em, "Ana Beatriz Lima");
            Pesquisador pessoaCaio = CenarioExpedicao.pesquisador(em, "Caio Nóbrega");
            Pesquisador pessoaCuringas = CenarioExpedicao.pesquisador(em, "Ravi 100%_Silva!");

            expedicao(em, "E1", cavernaAlfa, LocalDateTime.of(2026, 10, 5, 7, 0), "20000.00", pessoaAna, pessoaCaio);
            expedicao(em, "E2", cavernaAlfa, LocalDateTime.of(2026, 10, 31, 23, 59, 59), "10000.00", pessoaAna);
            cancelar(expedicao(em, "E3", cavernaBeta, LocalDateTime.of(2026, 11, 1, 0, 0), "30000.00"));
            autorizar(expedicao(em, "E4", cavernaBeta, LocalDateTime.of(2026, 12, 15, 8, 0), "20000.00", pessoaAna,
                    pessoaCaio, pessoaCuringas));
            expedicao(em, "E5", cavernaAlfa, LocalDateTime.of(2027, 1, 10, 8, 0), "20000.01", pessoaCaio);

            alfa = cavernaAlfa.getId();
            beta = cavernaBeta.getId();
            vazia = cavernaVazia.getId();
            ana = pessoaAna.getId();
            caio = pessoaCaio.getId();
            return null;
        });
    }

    @Test
    void semFiltroListaTodas() {
        assertResultado(filtro(), "E1", "E2", "E3", "E4", "E5");
    }

    @Test
    void filtraPorSituacao() {
        assertResultado(filtro().situacao(SituacaoExpedicao.PLANEJADA), "E1", "E2", "E5");
        assertResultado(filtro().situacao(SituacaoExpedicao.AUTORIZADA), "E4");
        assertResultado(filtro().situacao(SituacaoExpedicao.CONCLUIDA));
    }

    @Test
    void filtraPorPeriodoIncluindoOsDoisExtremos() {
        assertResultado(filtro().inicioDe("2026-10-05"), "E1", "E2", "E3", "E4", "E5");
        assertResultado(filtro().inicioDe("2026-10-06"), "E2", "E3", "E4", "E5");
        assertResultado(filtro().inicioAte("2026-10-31"), "E1", "E2");
        assertResultado(filtro().inicioAte("2026-10-30"), "E1");
        assertResultado(filtro().inicioDe("2026-11-01").inicioAte("2026-11-01"), "E3");
        assertResultado(filtro().inicioDe("2026-10-31").inicioAte("2026-12-15"), "E2", "E3", "E4");
        assertResultado(filtro().inicioDe("2027-01-11"));
    }

    @Test
    void filtraPorCaverna() {
        assertResultado(filtro().caverna(alfa), "E1", "E2", "E5");
        assertResultado(filtro().caverna(beta), "E3", "E4");
        assertResultado(filtro().caverna(vazia));
        assertResultado(filtro().caverna(-1L));
    }

    @Test
    void filtraPorOrcamentoMinimoIncluindoOValor() {
        assertResultado(filtro().orcamento("20000"), "E1", "E3", "E4", "E5");
        assertResultado(filtro().orcamento("20000.01"), "E3", "E5");
        assertResultado(filtro().orcamento("30000.00"), "E3");
        assertResultado(filtro().orcamento("30000.01"));
    }

    @Test
    void filtraPorParticipante() {
        assertResultado(filtro().participante(ana), "E1", "E2", "E4");
        assertResultado(filtro().participante(caio), "E1", "E4", "E5");
        assertResultado(filtro().participante(-1L));
    }

    @Test
    void filtraPorTrechoDoNomeSemDiferenciarMaiusculas() {
        assertResultado(filtro().nome("beatriz"), "E1", "E2", "E4");
        assertResultado(filtro().nome("NÓBREGA"), "E1", "E4", "E5");
        assertResultado(filtro().nome("  ana "), "E1", "E2", "E4");
        assertResultado(filtro().nome("Zuleica"));
        assertResultado(filtro().nome("   "), "E1", "E2", "E3", "E4", "E5");
    }

    @Test
    void trataOsCuringasDoLikeComoTexto() {
        for (String texto : List.of("%", "_", "!", "100%", "%_s", "silva!")) {
            assertResultado(filtro().nome(texto), "E4");
        }
        assertResultado(filtro().nome("a%a"));
        assertResultado(filtro().nome("an_"));
        assertResultado(filtro().nome("' or 1=1 --"));
    }

    @Test
    void idENomeValemParaOMesmoParticipante() {
        assertResultado(filtro().participante(caio).nome("nóbrega"), "E1", "E4", "E5");
        assertResultado(filtro().participante(caio).nome("ana"));
    }

    @Test
    void combinaOsFiltros() {
        assertResultado(filtro().situacao(SituacaoExpedicao.PLANEJADA).caverna(alfa).orcamento("20000"), "E1", "E5");
        assertResultado(filtro().caverna(alfa).participante(caio).inicioAte("2026-12-31"), "E1");
        assertResultado(filtro().situacao(SituacaoExpedicao.CANCELADA).nome("a"));
        assertResultado(filtro().situacao(SituacaoExpedicao.AUTORIZADA).inicioDe("2026-12-01").inicioAte("2026-12-31")
                .caverna(beta).orcamento("20000").participante(ana).nome("lima"), "E4");
    }

    @Test
    void naoRepeteExpedicaoComMaisDeUmParticipanteEncontrado() {
        assertResultado(filtro().nome("a"), "E1", "E2", "E4", "E5");

        List<String> paginadas = IntStream.range(0, 4)
                .mapToObj(i -> buscar(filtro().nome("a"), PageRequest.of(i, 1, Sort.by("inicioPrevisto"))))
                .peek(pagina -> assertEquals(4, pagina.getTotalElements()))
                .flatMap(pagina -> nomes(pagina).stream())
                .toList();
        assertEquals(List.of("E1", "E2", "E4", "E5"), paginadas);
    }

    @Test
    void ordenaEDesempataPeloId() {
        assertEquals(List.of("E3", "E5", "E1", "E4", "E2"),
                nomes(buscar(filtro(), PageRequest.of(0, 20, Sort.by("orcamentoAprovado").descending()))));
        assertEquals(List.of("E2", "E1", "E4", "E5", "E3"),
                nomes(buscar(filtro(), PageRequest.of(0, 20, Sort.by("orcamentoAprovado")))));
        assertEquals(List.of("E4", "E3", "E5", "E2", "E1"), nomes(buscar(filtro(), PageRequest.of(0, 20,
                Sort.by(Sort.Order.asc("situacao"), Sort.Order.desc("inicioPrevisto"))))));
        assertEquals(List.of("E1", "E2", "E3", "E4", "E5"), nomes(buscar(filtro(), Pageable.unpaged())));
    }

    @Test
    void ordenaPorQualquerPropriedadePermitidaMesmoComFiltroDeParticipante() {
        for (String propriedade : List.of("id", "codigo", "titulo", "situacao", "inicioPrevisto", "terminoPrevisto",
                "orcamentoAprovado", "maxParticipantes")) {
            for (Sort.Direction direcao : Sort.Direction.values()) {
                Page<Expedicao> pagina = buscar(filtro().nome("a"), PageRequest.of(0, 3, direcao, propriedade));
                assertEquals(3, pagina.getNumberOfElements(), propriedade);
                assertEquals(4, pagina.getTotalElements(), propriedade);
            }
        }
    }

    @Test
    void paginaEContaSomenteQuandoNecessario() {
        assertEquals(1, sql(filtro(), PageRequest.of(0, 20)).size());
        assertEquals(2, sql(filtro(), PageRequest.of(0, 2)).size());
        assertEquals(1, sql(filtro(), PageRequest.of(1, 3)).size());
        assertEquals(2, sql(filtro(), PageRequest.of(9, 20)).size());

        Page<Expedicao> segunda = buscar(filtro(), PageRequest.of(1, 2, Sort.by("inicioPrevisto")));
        assertEquals(List.of("E3", "E4"), nomes(segunda));
        assertEquals(5, segunda.getTotalElements());
        assertEquals(3, segunda.getTotalPages());

        Page<Expedicao> depoisDoFim = buscar(filtro().caverna(alfa), PageRequest.of(9, 20));
        assertEquals(List.of(), nomes(depoisDoFim));
        assertEquals(3, depoisDoFim.getTotalElements());
    }

    @Test
    void semFiltroNaoTemWhereNemJoinComParticipacao() {
        List<String> comandos = sql(filtro(), PageRequest.of(0, 2));

        comandos.forEach(comando -> {
            assertFalse(comando.contains(" where "), comando);
            assertFalse(comando.contains("participacao"), comando);
            assertFalse(comando.contains("distinct"), comando);
        });
        assertTrue(comandos.getFirst().contains(".caverna "), comandos.getFirst());
        assertFalse(comandos.getLast().contains(".caverna "), comandos.getLast());
    }

    @Test
    void filtroDaCavernaUsaAChaveEstrangeiraSemOutroJoin() {
        String contagem = sql(filtro().caverna(alfa), PageRequest.of(0, 2)).getLast();

        assertTrue(contagem.contains("caverna_id=?"), contagem);
        assertFalse(contagem.contains(" join "), contagem);
    }

    @Test
    void soFazOsJoinsQueOFiltroDeParticipanteExige() {
        sql(filtro().participante(ana), PageRequest.of(0, 2)).forEach(comando -> {
            assertTrue(comando.contains("distinct"), comando);
            assertTrue(comando.contains(".participacao "), comando);
            assertFalse(comando.contains(".pessoa "), comando);
        });
        sql(filtro().nome("a"), PageRequest.of(0, 2)).forEach(comando -> {
            assertTrue(comando.contains("distinct"), comando);
            assertTrue(comando.contains(".participacao "), comando);
            assertTrue(comando.contains(".pessoa "), comando);
            assertFalse(comando.contains(".pesquisador "), comando);
        });
    }

    @Test
    void trazACavernaNoMesmoComando() {
        List<String> comandos = sql(filtro().nome("a"), PageRequest.of(0, 20));

        assertEquals(1, comandos.size(), comandos.toString());
    }

    private void assertResultado(Filtro filtro, String... esperadas) {
        Page<Expedicao> pagina = buscar(filtro, PAGINA);
        assertEquals(List.of(esperadas), nomes(pagina));
        assertEquals(esperadas.length, pagina.getTotalElements());
        if (esperadas.length > 1) {
            assertEquals(esperadas.length, buscar(filtro, PageRequest.of(0, 1)).getTotalElements());
        }
    }

    private Page<Expedicao> buscar(Filtro filtro, Pageable paginacao) {
        return transacao(em -> CenarioExpedicao.repositorio(em).buscarComFiltros(filtro.montar(), paginacao));
    }

    private List<String> sql(Filtro filtro, Pageable paginacao) {
        List<String> comandos = new ArrayList<>();
        try (EntityManager em = fabrica().unwrap(SessionFactory.class).withOptions()
                .statementInspector(comando -> {
                    comandos.add(comando);
                    return comando;
                }).openSession()) {
            CenarioExpedicao.repositorio(em).buscarComFiltros(filtro.montar(), paginacao)
                    .forEach(expedicao -> expedicao.getCaverna().getNomeOficial());
        }
        return comandos;
    }

    private List<String> nomes(Page<Expedicao> pagina) {
        return pagina.map(expedicao -> nomes.get(expedicao.getId())).getContent();
    }

    private Expedicao expedicao(EntityManager em, String nome, Caverna caverna, LocalDateTime inicio,
                                String orcamento, Pesquisador... participantes) {
        Expedicao expedicao = CenarioExpedicao.expedicao(em, caverna, inicio, orcamento);
        for (Pesquisador participante : participantes) {
            expedicao.adicionarParticipante(participante, PapelParticipante.PESQUISADOR, CenarioExpedicao.DIARIA, 3)
                    .confirmar(CenarioExpedicao.HOJE);
        }
        nomes.put(expedicao.getId(), nome);
        return expedicao;
    }

    private static void cancelar(Expedicao expedicao) {
        expedicao.cancelar(false);
    }

    private static void autorizar(Expedicao expedicao) {
        expedicao.registrarAutorizacao(new AutorizacaoAmbiental("AUT-" + CenarioExpedicao.sufixo(20), "ICMBio",
                CenarioExpedicao.HOJE, CenarioExpedicao.HOJE.plusMonths(6), SituacaoAutorizacao.VIGENTE,
                new byte[]{37, 80, 68, 70}));
        expedicao.autorizar(CenarioExpedicao.HOJE);
    }

    private static Filtro filtro() {
        return new Filtro();
    }

    private static final class Filtro {

        private SituacaoExpedicao situacao;
        private LocalDate inicioDe;
        private LocalDate inicioAte;
        private Long cavernaId;
        private BigDecimal orcamentoMinimo;
        private Long participanteId;
        private String participanteNome;

        Filtro situacao(SituacaoExpedicao valor) {
            situacao = valor;
            return this;
        }

        Filtro inicioDe(String valor) {
            inicioDe = LocalDate.parse(valor);
            return this;
        }

        Filtro inicioAte(String valor) {
            inicioAte = LocalDate.parse(valor);
            return this;
        }

        Filtro caverna(Long valor) {
            cavernaId = valor;
            return this;
        }

        Filtro orcamento(String valor) {
            orcamentoMinimo = new BigDecimal(valor);
            return this;
        }

        Filtro participante(Long valor) {
            participanteId = valor;
            return this;
        }

        Filtro nome(String valor) {
            participanteNome = valor;
            return this;
        }

        ExpedicaoFiltro montar() {
            return new ExpedicaoFiltro(situacao, inicioDe, inicioAte, cavernaId, orcamentoMinimo, participanteId,
                    participanteNome);
        }
    }
}
