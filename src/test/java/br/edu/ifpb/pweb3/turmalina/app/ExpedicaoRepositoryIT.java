package br.edu.ifpb.pweb3.turmalina.app;

import br.edu.ifpb.pweb3.turmalina.consulta.dto.ParticipanteResumo;
import br.edu.ifpb.pweb3.turmalina.dominio.Caverna;
import br.edu.ifpb.pweb3.turmalina.dominio.Expedicao;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.PapelParticipante;
import br.edu.ifpb.pweb3.turmalina.repository.ExpedicaoRepository;
import br.edu.ifpb.pweb3.turmalina.repository.SetorRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceUnitUtil;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;

import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpedicaoRepositoryIT extends IntegracaoPostgres {

    @Test
    void reconheceCodigoJaCadastrado() {
        String codigo = transacao(em -> CenarioExpedicao.expedicao(em,
                CenarioExpedicao.caverna(em, "Gruta Alfa")).getCodigo());

        transacao(em -> {
            ExpedicaoRepository repositorio = repositorio(em);
            assertTrue(repositorio.existsByCodigo(codigo));
            assertFalse(repositorio.existsByCodigo("EXP-INEXISTENTE"));
            return null;
        });
    }

    @Test
    void buscaComCavernaESetoresPelaConsultaNomeadaDoOrmXml() {
        Long id = transacao(em -> {
            Caverna caverna = CenarioExpedicao.caverna(em, "Gruta Alfa", "Entrada", "Salão principal", "Galeria");
            Expedicao expedicao = CenarioExpedicao.expedicao(em, caverna);
            expedicao.abrangerSetor(caverna.getSetores().get(0));
            expedicao.abrangerSetor(caverna.getSetores().get(1));
            return expedicao.getId();
        });
        PersistenceUnitUtil util = fabrica().getPersistenceUnitUtil();

        transacao(em -> {
            ExpedicaoRepository repositorio = repositorio(em);
            Expedicao expedicao = contarComandos(1, () -> repositorio.buscarComCavernaESetores(id)).orElseThrow();

            assertTrue(util.isLoaded(expedicao.getCaverna()));
            assertEquals("Gruta Alfa", expedicao.getCaverna().getNomeOficial());
            assertEquals(2, expedicao.getSetores().size());
            assertFalse(util.isLoaded(expedicao.getPlanoSeguranca()));
            assertFalse(util.isLoaded(expedicao, "participacoes"));
            assertTrue(repositorio.buscarComCavernaESetores(-1L).isEmpty());
            return null;
        });
    }

    @Test
    void buscaExpedicaoQueNaoAbrangeNenhumSetor() {
        Long id = transacao(em -> CenarioExpedicao.expedicao(em,
                CenarioExpedicao.caverna(em, "Gruta Alfa", "Entrada")).getId());

        transacao(em -> {
            assertTrue(repositorio(em).buscarComCavernaESetores(id).orElseThrow().getSetores().isEmpty());
            return null;
        });
    }

    @Test
    void listaParticipantesPorProjecaoSemCarregarEntidades() {
        Long[] ids = transacao(em -> {
            Caverna caverna = CenarioExpedicao.caverna(em, "Gruta Alfa");
            Expedicao expedicao = CenarioExpedicao.expedicao(em, caverna);
            expedicao.adicionarParticipante(CenarioExpedicao.pesquisador(em, "Caio Nóbrega"),
                    PapelParticipante.PESQUISADOR, CenarioExpedicao.DIARIA, 3);
            expedicao.adicionarParticipante(CenarioExpedicao.pesquisador(em, "Ana Beatriz Lima"),
                    PapelParticipante.COORDENADOR, CenarioExpedicao.DIARIA, 3).confirmar(CenarioExpedicao.HOJE);
            return new Long[]{expedicao.getId(), CenarioExpedicao.expedicao(em, caverna).getId()};
        });

        transacao(em -> {
            ExpedicaoRepository repositorio = repositorio(em);
            List<ParticipanteResumo> participantes = contarComandos(1, () -> repositorio.listarParticipantes(ids[0]));

            assertEquals(List.of("Ana Beatriz Lima", "Caio Nóbrega"),
                    participantes.stream().map(ParticipanteResumo::nome).toList());
            assertEquals(CenarioExpedicao.HOJE, participantes.getFirst().dataConfirmacao());
            assertTrue(repositorio.listarParticipantes(ids[1]).isEmpty());
            assertEquals(0, em.unwrap(Session.class).getStatistics().getEntityCount());
            return null;
        });
    }

    @Test
    void reconheceColetaEMovimentacaoDaExpedicao() {
        Long[] ids = transacao(em -> {
            Caverna caverna = CenarioExpedicao.caverna(em, "Gruta Alfa", "Entrada");
            Expedicao comColeta = CenarioExpedicao.expedicao(em, caverna);
            comColeta.abrangerSetor(caverna.getSetores().getFirst());
            comColeta.registrarColeta(caverna.getSetores().getFirst(), CenarioExpedicao.pesquisador(em, "Ana Lima"),
                    CenarioExpedicao.INICIO.plusHours(3), "Coleta manual");
            Expedicao comMovimentacao = CenarioExpedicao.expedicao(em, caverna);
            CenarioExpedicao.movimentacao(em, comMovimentacao);
            return new Long[]{comColeta.getId(), comMovimentacao.getId()};
        });

        transacao(em -> {
            ExpedicaoRepository repositorio = repositorio(em);
            assertTrue(repositorio.possuiColeta(ids[0]));
            assertFalse(repositorio.possuiMovimentacao(ids[0]));
            assertFalse(repositorio.possuiColeta(ids[1]));
            assertTrue(repositorio.possuiMovimentacao(ids[1]));
            return null;
        });
    }

    @Test
    void listaPaginaComCavernaSemConsultasAdicionais() {
        transacao(em -> {
            for (String nome : List.of("Gruta Alfa", "Furna Beta", "Lapa Gama")) {
                CenarioExpedicao.expedicao(em, CenarioExpedicao.caverna(em, nome));
            }
            return null;
        });

        transacao(em -> {
            ExpedicaoRepository repositorio = repositorio(em);
            Page<Expedicao> pagina = contarComandos(2, () -> {
                Page<Expedicao> encontrada = repositorio.findAll(PageRequest.of(0, 2, Sort.by("inicioPrevisto", "id")));
                encontrada.forEach(e -> e.getCaverna().getNomeOficial());
                return encontrada;
            });

            assertEquals(2, pagina.getNumberOfElements());
            assertTrue(pagina.getTotalElements() >= 3);
            assertTrue(pagina.hasNext());
            return null;
        });
    }

    @Test
    void buscaSetoresPorId() {
        Long[] ids = transacao(em -> {
            Caverna caverna = CenarioExpedicao.caverna(em, "Gruta Alfa", "Entrada", "Galeria");
            em.flush();
            return new Long[]{caverna.getSetores().get(0).getId(), caverna.getSetores().get(1).getId()};
        });

        transacao(em -> {
            SetorRepository setores = new JpaRepositoryFactory(em).getRepository(SetorRepository.class);
            assertEquals(2, contarComandos(1, () -> setores.findAllById(List.of(ids[0], ids[1], -1L))).size());
            return null;
        });
    }

    private ExpedicaoRepository repositorio(EntityManager em) {
        return new JpaRepositoryFactory(em).getRepository(ExpedicaoRepository.class);
    }

    private <T> T contarComandos(long esperado, Supplier<T> consulta) {
        Statistics estatisticas = fabrica().unwrap(SessionFactory.class).getStatistics();
        estatisticas.setStatisticsEnabled(true);
        estatisticas.clear();
        try {
            T resultado = consulta.get();
            assertEquals(esperado, estatisticas.getPrepareStatementCount());
            return resultado;
        } finally {
            estatisticas.setStatisticsEnabled(false);
        }
    }
}
