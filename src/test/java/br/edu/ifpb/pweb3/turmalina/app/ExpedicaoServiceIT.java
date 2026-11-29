package br.edu.ifpb.pweb3.turmalina.app;

import br.edu.ifpb.pweb3.turmalina.consulta.dto.ParticipanteResumo;
import br.edu.ifpb.pweb3.turmalina.dominio.AutorizacaoAmbiental;
import br.edu.ifpb.pweb3.turmalina.dominio.Caverna;
import br.edu.ifpb.pweb3.turmalina.dominio.Expedicao;
import br.edu.ifpb.pweb3.turmalina.dominio.Pessoa;
import br.edu.ifpb.pweb3.turmalina.dominio.RelatorioFinal;
import br.edu.ifpb.pweb3.turmalina.dominio.Setor;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.PapelParticipante;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoAutorizacao;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoExpedicao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoAtualizacao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoCriacao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoDetalhe;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoFiltro;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoResumo;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.PlanoSegurancaDados;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.SetorResumo;
import br.edu.ifpb.pweb3.turmalina.exception.ConflitoException;
import br.edu.ifpb.pweb3.turmalina.exception.RecursoNaoEncontradoException;
import br.edu.ifpb.pweb3.turmalina.mapper.CavernaMapperImpl;
import br.edu.ifpb.pweb3.turmalina.mapper.ExpedicaoMapperImpl;
import br.edu.ifpb.pweb3.turmalina.repository.CavernaRepository;
import br.edu.ifpb.pweb3.turmalina.repository.SetorRepository;
import br.edu.ifpb.pweb3.turmalina.service.ExpedicaoService;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpedicaoServiceIT extends IntegracaoPostgres {

    private static final LocalDateTime INICIO = CenarioExpedicao.INICIO;
    private static final LocalDateTime TERMINO = CenarioExpedicao.TERMINO;
    private static final ExpedicaoFiltro SEM_FILTRO = new ExpedicaoFiltro(null, null, null, null, null, null, null);
    private static final byte[] MAPA = {10, 20, 30, 40};
    private static final PlanoSegurancaDados PLANO = new PlanoSegurancaDados("Retornar pela galeria principal",
            "Portaria do parque", 120, "83999990000", true);
    private static final PlanoSegurancaDados OUTRO_PLANO = new PlanoSegurancaDados("Sair pela entrada lateral",
            "Estacionamento", 90, "83988887777", false);

    @Test
    void criaExpedicaoPlanejadaComSetoresEPlano() {
        Gruta gruta = gruta();
        String codigo = codigo();

        ExpedicaoDetalhe criada = executar(servico -> servico.criar(criacao(codigo, gruta.id(),
                Set.of(gruta.entrada(), gruta.salao()))));
        ExpedicaoDetalhe lida = executar(servico -> servico.buscar(criada.id()));

        assertNotNull(criada.id());
        assertEquals(codigo, lida.codigo());
        assertEquals(SituacaoExpedicao.PLANEJADA, lida.situacao());
        assertEquals(gruta.id(), lida.caverna().id());
        assertEquals(List.of("Entrada", "Salão principal"), denominacoes(criada));
        assertEquals(List.of("Entrada", "Salão principal"), denominacoes(lida));
        assertEquals(PLANO, lida.planoSeguranca());
        assertEquals(0, BigDecimal.ZERO.compareTo(lida.custoRealizado()));
        assertEquals(List.of(), lida.participantes());
        assertFalse(lida.possuiRelatorioFinal());
    }

    @Test
    void criaExpedicaoSemSetores() {
        Gruta gruta = gruta();

        assertEquals(List.of(), executar(s -> s.criar(criacao(codigo(), gruta.id(), Set.of()))).setores());
    }

    @Test
    void recusaCriarComCodigoRepetido() {
        Gruta gruta = gruta();
        String codigo = codigo();
        executar(servico -> servico.criar(criacao(codigo, gruta.id(), Set.of())));

        ConflitoException erro = assertThrows(ConflitoException.class,
                () -> executar(servico -> servico.criar(criacao(codigo, gruta.id(), Set.of()))));

        assertEquals("Já existe expedição com o código " + codigo + ".", erro.getMessage());
    }

    @Test
    void recusaCriarComCavernaOuSetorInexistente() {
        Gruta gruta = gruta();

        assertEquals("Caverna 999999 não encontrada.", assertThrows(RecursoNaoEncontradoException.class,
                () -> executar(s -> s.criar(criacao(codigo(), 999999L, Set.of())))).getMessage());
        assertEquals("Setor 888888 não encontrado.", assertThrows(RecursoNaoEncontradoException.class,
                () -> executar(s -> s.criar(criacao(codigo(), gruta.id(),
                        Set.of(gruta.entrada(), 999999L, 888888L))))).getMessage());
    }

    @Test
    void recusaCriarComSetorDeOutraCavernaSemGravarNada() {
        Gruta gruta = gruta();
        Gruta outra = gruta();
        String codigo = codigo();

        assertThrows(IllegalArgumentException.class, () -> executar(s -> s.criar(criacao(codigo, gruta.id(),
                Set.of(gruta.entrada(), outra.entrada())))));

        transacao(em -> {
            assertFalse(CenarioExpedicao.repositorio(em).existsByCodigo(codigo));
            return null;
        });
    }

    @Test
    void buscaDetalheComTresComandos() {
        Long id = transacao(em -> {
            Caverna caverna = CenarioExpedicao.caverna(em, "Gruta Alfa", "Entrada", "Salão principal");
            Expedicao expedicao = CenarioExpedicao.expedicao(em, caverna);
            caverna.getSetores().forEach(expedicao::abrangerSetor);
            expedicao.adicionarParticipante(CenarioExpedicao.pesquisador(em, "Ana Beatriz Lima"),
                    PapelParticipante.COORDENADOR, CenarioExpedicao.DIARIA, 3);
            expedicao.adicionarParticipante(CenarioExpedicao.pesquisador(em, "Caio Nóbrega"),
                    PapelParticipante.PESQUISADOR, CenarioExpedicao.DIARIA, 3);
            concluir(expedicao);
            return expedicao.getId();
        });

        ExpedicaoDetalhe detalhe = transacao(em -> contarComandos(3, () -> servico(em).buscar(id)));

        assertEquals(List.of("Ana Beatriz Lima", "Caio Nóbrega"),
                detalhe.participantes().stream().map(ParticipanteResumo::nome).toList());
        assertEquals(List.of("Entrada", "Salão principal"), denominacoes(detalhe));
        assertTrue(detalhe.possuiRelatorioFinal());
        assertEquals(SituacaoExpedicao.CONCLUIDA, detalhe.situacao());
    }

    @Test
    void naoEncontraExpedicaoInexistente() {
        assertEquals("Expedição 999999 não encontrada.", assertThrows(RecursoNaoEncontradoException.class,
                () -> executar(servico -> servico.buscar(999999L))).getMessage());
        assertThrows(RecursoNaoEncontradoException.class,
                () -> executar(servico -> servico.atualizar(999999L, atualizacao(Set.of(), 5))));
        assertThrows(RecursoNaoEncontradoException.class, () -> remover(999999L));
    }

    @Test
    void listaPaginadaEOrdenadaSemConsultasAdicionais() {
        transacao(em -> {
            for (String orcamento : List.of("900000.00", "700000.00", "800000.00")) {
                CenarioExpedicao.expedicao(em, CenarioExpedicao.caverna(em, "Gruta Alfa"), INICIO, orcamento);
            }
            return null;
        });

        Page<ExpedicaoResumo> pagina = transacao(em -> contarComandos(2, () -> servico(em).listar(
                SEM_FILTRO, PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "orcamentoAprovado")))));

        assertEquals(List.of(new BigDecimal("900000.00"), new BigDecimal("800000.00")),
                pagina.map(ExpedicaoResumo::orcamentoAprovado).getContent());
        assertEquals("Gruta Alfa", pagina.getContent().getFirst().cavernaNome());
        assertTrue(pagina.getTotalElements() >= 3);
    }

    @Test
    void recusaOrdenarPorPropriedadeNaoPermitida() {
        for (String propriedade : List.of("senha", "setores", "planoSeguranca.mapaRota", "caverna.nomeOficial")) {
            assertThrows(IllegalArgumentException.class, () -> executar(servico -> servico.listar(
                    SEM_FILTRO, PageRequest.of(0, 20, Sort.by("codigo", propriedade)))), propriedade);
        }
        assertThrows(IllegalArgumentException.class, () -> executar(servico -> servico.listar(
                SEM_FILTRO, PageRequest.of(0, 20, Sort.by(Sort.Order.asc("titulo").ignoreCase())))));
    }

    @Test
    void recusaPaginaForaDoAlcance() {
        assertEquals("A página solicitada está além do limite permitido.",
                assertThrows(IllegalArgumentException.class, () -> executar(servico -> servico.listar(
                        SEM_FILTRO, PageRequest.of(Integer.MAX_VALUE, 2)))).getMessage());
        assertEquals(0, executar(servico -> servico.listar(SEM_FILTRO, PageRequest.of(Integer.MAX_VALUE, 1)))
                .getNumberOfElements());
        assertTrue(executar(servico -> servico.listar(SEM_FILTRO, Pageable.unpaged())).isFirst());
    }

    @Test
    void listaSomenteAsExpedicoesDoFiltro() {
        Gruta gruta = gruta();
        Long id = executar(s -> s.criar(criacao(codigo(), gruta.id(), Set.of()))).id();

        assertEquals(List.of(id), executar(s -> s.listar(
                new ExpedicaoFiltro(SituacaoExpedicao.PLANEJADA, INICIO.toLocalDate(), INICIO.toLocalDate(),
                        gruta.id(), new BigDecimal("12000"), null, " "), PageRequest.of(0, 20)))
                .map(ExpedicaoResumo::id).getContent());
        assertEquals(List.of(), executar(s -> s.listar(
                new ExpedicaoFiltro(SituacaoExpedicao.CANCELADA, null, null, gruta.id(), null, null, null),
                PageRequest.of(0, 20))).getContent());
    }

    @Test
    void recusaPeriodoDoFiltroInvertidoOuForaDoAlcance() {
        assertEquals("O parâmetro 'inicioDe' não pode ser posterior a 'inicioAte'.",
                recusa(periodo(LocalDate.of(2026, 10, 2), LocalDate.of(2026, 10, 1))));
        assertEquals("O ano do parâmetro 'inicioDe' deve estar entre 1 e 9999.",
                recusa(periodo(LocalDate.of(0, 12, 31), null)));
        assertEquals("O ano do parâmetro 'inicioAte' deve estar entre 1 e 9999.",
                recusa(periodo(null, LocalDate.of(10000, 1, 1))));
        assertEquals("O ano do parâmetro 'inicioDe' deve estar entre 1 e 9999.",
                recusa(periodo(LocalDate.MIN, null)));
        assertEquals("O ano do parâmetro 'inicioAte' deve estar entre 1 e 9999.",
                recusa(periodo(null, LocalDate.MAX)));

        assertEquals(0, executar(s -> s.listar(periodo(LocalDate.of(9999, 12, 31), LocalDate.of(9999, 12, 31)),
                PageRequest.of(0, 20))).getTotalElements());
        assertEquals(0, executar(s -> s.listar(periodo(LocalDate.of(1, 1, 1), LocalDate.of(1, 1, 1)),
                PageRequest.of(0, 20))).getTotalElements());
    }

    @Test
    void recusaOrcamentoOuNomeInvalidoNoFiltro() {
        String mensagem = "O parâmetro 'orcamentoMinimo' deve estar entre 0 e 9999999999.99, com até 2 casas decimais.";
        for (String valor : List.of("-0.01", "10000000000", "0.001", "1E+2147483647", "1E-2147483647")) {
            assertEquals(mensagem, recusa(orcamento(valor)), valor);
        }
        for (String valor : List.of("0", "9999999999.99", "1E+9")) {
            executar(s -> s.listar(orcamento(valor), PageRequest.of(0, 20)));
        }
        assertEquals("O parâmetro 'participanteNome' contém caractere inválido.",
                recusa(new ExpedicaoFiltro(null, null, null, null, null, null, "a\0b")));
    }

    @Test
    void atualizaDadosSetoresEPlanoPreservandoOMapaDeRota() {
        Gruta gruta = gruta();
        String codigo = codigo();
        Long id = executar(s -> s.criar(criacao(codigo, gruta.id(), Set.of(gruta.entrada(), gruta.salao())))).id();
        Long plano = transacao(em -> {
            Expedicao expedicao = em.find(Expedicao.class, id);
            expedicao.getPlanoSeguranca().setMapaRota(MAPA);
            return expedicao.getPlanoSeguranca().getId();
        });

        ExpedicaoDetalhe resposta = executar(s -> s.atualizar(id,
                atualizacao(Set.of(gruta.salao(), gruta.galeria()), 8)));
        ExpedicaoDetalhe lida = executar(servico -> servico.buscar(id));

        assertEquals(resposta, lida);
        assertEquals(List.of("Galeria", "Salão principal"), denominacoes(lida));
        assertEquals(codigo, lida.codigo());
        assertEquals("Novo título", lida.titulo());
        assertEquals("Novo objetivo", lida.objetivo());
        assertEquals(INICIO.plusDays(1), lida.inicioPrevisto());
        assertEquals(TERMINO.plusDays(1), lida.terminoPrevisto());
        assertEquals(new BigDecimal("15000.50"), lida.orcamentoAprovado());
        assertEquals(8, lida.maxParticipantes());
        assertEquals(OUTRO_PLANO, lida.planoSeguranca());
        transacao(em -> {
            Expedicao expedicao = em.find(Expedicao.class, id);
            assertEquals(plano, expedicao.getPlanoSeguranca().getId());
            assertArrayEquals(MAPA, expedicao.getPlanoSeguranca().getMapaRota());
            return null;
        });
    }

    @Test
    void atualizarSemSetoresEsvaziaAColecao() {
        Gruta gruta = gruta();
        Long id = executar(s -> s.criar(criacao(codigo(), gruta.id(), Set.of(gruta.entrada(), gruta.salao())))).id();

        executar(servico -> servico.atualizar(id, atualizacao(Set.of(), 5)));

        assertEquals(List.of(), executar(servico -> servico.buscar(id)).setores());
    }

    @Test
    void recusaAtualizarExpedicaoEncerradaSemAlterarNada() {
        Gruta gruta = gruta();
        Long id = executar(s -> s.criar(criacao(codigo(), gruta.id(), Set.of(gruta.entrada())))).id();
        transacao(em -> {
            em.find(Expedicao.class, id).cancelar(false);
            return null;
        });

        assertThrows(IllegalStateException.class, () -> executar(servico -> servico.atualizar(id,
                atualizacao(Set.of(gruta.galeria()), 8))));
        assertOriginal(id);
    }

    @Test
    void verificaASituacaoAntesDeMexerNosSetoresENoPlano() {
        Gruta gruta = gruta();
        Long id = executar(s -> s.criar(criacao(codigo(), gruta.id(), Set.of(gruta.entrada())))).id();

        transacao(em -> {
            Expedicao expedicao = em.find(Expedicao.class, id);
            expedicao.cancelar(false);
            em.flush();
            assertThrows(IllegalStateException.class, () -> servico(em).atualizar(id,
                    atualizacao(Set.of(gruta.galeria()), 8)));
            assertEquals(List.of("Entrada"), expedicao.getSetores().stream().map(Setor::getDenominacao).toList());
            assertEquals("Portaria do parque", expedicao.getPlanoSeguranca().getPontoEncontroExterno());
            return null;
        });
    }

    @Test
    void recusaAtualizarComLimiteMenorQueOsParticipantes() {
        Gruta gruta = gruta();
        Long id = executar(s -> s.criar(criacao(codigo(), gruta.id(), Set.of(gruta.entrada())))).id();
        transacao(em -> {
            Expedicao expedicao = em.find(Expedicao.class, id);
            for (String nome : List.of("Ana Beatriz Lima", "Caio Nóbrega")) {
                expedicao.adicionarParticipante(CenarioExpedicao.pesquisador(em, nome), PapelParticipante.PESQUISADOR,
                        CenarioExpedicao.DIARIA, 3);
            }
            return null;
        });

        assertThrows(IllegalStateException.class,
                () -> executar(servico -> servico.atualizar(id, atualizacao(Set.of(), 1))));
        assertOriginal(id);
        assertEquals(2, executar(s -> s.atualizar(id, atualizacao(Set.of(), 2))).participantes().size());
    }

    @Test
    void recusaAtualizarComPeriodoOuSetorInvalido() {
        Gruta gruta = gruta();
        Gruta outra = gruta();
        Long id = executar(s -> s.criar(criacao(codigo(), gruta.id(), Set.of(gruta.entrada())))).id();

        assertThrows(IllegalArgumentException.class, () -> executar(s -> s.atualizar(id, new ExpedicaoAtualizacao(
                "Novo título", "Novo objetivo", TERMINO, INICIO, BigDecimal.TEN, 5, Set.of(), OUTRO_PLANO))));
        assertThrows(IllegalArgumentException.class,
                () -> executar(s -> s.atualizar(id, atualizacao(Set.of(outra.entrada()), 5))));
        assertThrows(RecursoNaoEncontradoException.class,
                () -> executar(s -> s.atualizar(id, atualizacao(Set.of(999999L), 5))));
        assertOriginal(id);
    }

    @Test
    void recusaRetirarSetorComColetaSemAlterarNada() {
        Gruta gruta = gruta();
        Long id = executar(s -> s.criar(criacao(codigo(), gruta.id(), Set.of(gruta.entrada())))).id();
        registrarColeta(id, gruta.entrada());

        assertThrows(IllegalStateException.class,
                () -> executar(servico -> servico.atualizar(id, atualizacao(Set.of(gruta.salao()), 5))));
        assertOriginal(id);
        assertEquals(List.of("Entrada", "Galeria"), denominacoes(executar(servico -> servico.atualizar(id,
                atualizacao(Set.of(gruta.entrada(), gruta.galeria()), 5)))));
    }

    @Test
    void removeAExpedicaoEPreservaCavernaSetorEPessoa() {
        Gruta gruta = gruta();
        Long id = executar(s -> s.criar(criacao(codigo(), gruta.id(), Set.of(gruta.entrada())))).id();
        Long[] ids = transacao(em -> {
            Expedicao expedicao = em.find(Expedicao.class, id);
            expedicao.getPlanoSeguranca().setMapaRota(MAPA);
            Pessoa pessoa = CenarioExpedicao.pesquisador(em, "Ana Beatriz Lima");
            expedicao.adicionarParticipante(pessoa, PapelParticipante.COORDENADOR, CenarioExpedicao.DIARIA, 3);
            concluir(expedicao);
            em.flush();
            return new Long[]{expedicao.getPlanoSeguranca().getId(), pessoa.getId(),
                    expedicao.getRelatorioFinal().orElseThrow().getId()};
        });

        remover(id);

        transacao(em -> {
            assertNull(em.find(Expedicao.class, id));
            assertEquals(0, contar(em, "plano_seguranca", "id", ids[0]));
            assertEquals(0, contar(em, "relatorio_final", "id", ids[2]));
            assertEquals(0, contar(em, "participacao", "expedicao_id", id));
            assertEquals(0, contar(em, "autorizacao_ambiental", "expedicao_id", id));
            assertEquals(0, contar(em, "expedicao_setor", "expedicao_id", id));
            assertEquals(1, contar(em, "pessoa", "id", ids[1]));
            assertEquals(1, contar(em, "caverna", "id", gruta.id()));
            assertEquals(1, contar(em, "setor", "id", gruta.entrada()));
            return null;
        });
    }

    @Test
    void recusaRemoverExpedicaoComColeta() {
        Gruta gruta = gruta();
        Long id = executar(s -> s.criar(criacao(codigo(), gruta.id(), Set.of(gruta.entrada())))).id();
        registrarColeta(id, gruta.entrada());

        assertEquals("A expedição " + id + " tem coletas e não pode ser removida.",
                assertThrows(ConflitoException.class, () -> remover(id)).getMessage());
        transacao(em -> {
            assertEquals(1, contar(em, "coleta", "expedicao_id", id));
            return null;
        });
    }

    @Test
    void recusaRemoverExpedicaoComMovimentacaoDeEquipamento() {
        Long id = transacao(em -> {
            Expedicao expedicao = CenarioExpedicao.expedicao(em, CenarioExpedicao.caverna(em, "Gruta Alfa"));
            CenarioExpedicao.movimentacao(em, expedicao);
            return expedicao.getId();
        });

        assertEquals("A expedição " + id + " tem movimentações de equipamento e não pode ser removida.",
                assertThrows(ConflitoException.class, () -> remover(id)).getMessage());
        transacao(em -> {
            assertEquals(1, contar(em, "movimentacao_equipamento", "expedicao_id", id));
            return null;
        });
    }

    @Test
    void cadaOperacaoAbreEConfirmaAPropriaTransacao() {
        ExpedicaoService servico = servicoTransacional();
        Gruta gruta = gruta();

        Long id = servico.criar(criacao(codigo(), gruta.id(), Set.of(gruta.entrada()))).id();
        assertOriginal(id);
        assertEquals(PLANO, servico.buscar(id).planoSeguranca());

        assertThrows(IllegalArgumentException.class,
                () -> servico.atualizar(id, atualizacao(Set.of(gruta().entrada()), 5)));
        assertOriginal(id);

        servico.atualizar(id, atualizacao(Set.of(gruta.galeria()), 8));
        assertEquals("Novo título", servico.buscar(id).titulo());
        assertEquals(List.of("Galeria"), denominacoes(servico.buscar(id)));
        assertTrue(servico.listar(SEM_FILTRO, PageRequest.of(0, 1000)).stream()
                .anyMatch(resumo -> resumo.id().equals(id) && "Gruta Alfa".equals(resumo.cavernaNome())));

        servico.remover(id);
        assertThrows(RecursoNaoEncontradoException.class, () -> servico.buscar(id));
    }

    private void assertOriginal(Long id) {
        ExpedicaoDetalhe atual = executar(servico -> servico.buscar(id));
        assertEquals("Levantamento da fauna cavernícola", atual.titulo());
        assertEquals("Registrar a fauna dos salões", atual.objetivo());
        assertEquals(INICIO, atual.inicioPrevisto());
        assertEquals(TERMINO, atual.terminoPrevisto());
        assertEquals(new BigDecimal("12000.00"), atual.orcamentoAprovado());
        assertEquals(5, atual.maxParticipantes());
        assertEquals(List.of("Entrada"), denominacoes(atual));
        assertEquals(PLANO, atual.planoSeguranca());
    }

    private void concluir(Expedicao expedicao) {
        expedicao.registrarAutorizacao(new AutorizacaoAmbiental("AUT-" + CenarioExpedicao.sufixo(20), "ICMBio",
                CenarioExpedicao.HOJE, CenarioExpedicao.HOJE.plusMonths(3), SituacaoAutorizacao.VIGENTE,
                new byte[]{37, 80, 68, 70}));
        expedicao.autorizar(CenarioExpedicao.HOJE);
        expedicao.iniciar();
        expedicao.concluir(new BigDecimal("8750.40"));
        expedicao.anexarRelatorioFinal(new RelatorioFinal("Relatório final", "Resumo", CenarioExpedicao.HOJE, 42,
                new byte[]{1, 2, 3}));
    }

    private void registrarColeta(Long expedicaoId, Long setorId) {
        transacao(em -> em.find(Expedicao.class, expedicaoId).registrarColeta(em.find(Setor.class, setorId),
                CenarioExpedicao.pesquisador(em, "Ana Beatriz Lima"), INICIO.plusHours(3), "Coleta manual"));
    }

    private Gruta gruta() {
        return transacao(em -> {
            Caverna caverna = CenarioExpedicao.caverna(em, "Gruta Alfa", "Entrada", "Salão principal", "Galeria");
            em.flush();
            return new Gruta(caverna.getId(), caverna.getSetores().get(0).getId(),
                    caverna.getSetores().get(1).getId(), caverna.getSetores().get(2).getId());
        });
    }

    private static String codigo() {
        return "EXP-" + CenarioExpedicao.sufixo(12);
    }

    private static ExpedicaoCriacao criacao(String codigo, Long cavernaId, Set<Long> setorIds) {
        return new ExpedicaoCriacao(codigo, "Levantamento da fauna cavernícola", "Registrar a fauna dos salões",
                cavernaId, INICIO, TERMINO, new BigDecimal("12000.00"), 5, setorIds, PLANO);
    }

    private static ExpedicaoAtualizacao atualizacao(Set<Long> setorIds, int maxParticipantes) {
        return new ExpedicaoAtualizacao("Novo título", "Novo objetivo", INICIO.plusDays(1), TERMINO.plusDays(1),
                new BigDecimal("15000.50"), maxParticipantes, setorIds, OUTRO_PLANO);
    }

    private static ExpedicaoFiltro periodo(LocalDate de, LocalDate ate) {
        return new ExpedicaoFiltro(null, de, ate, null, null, null, null);
    }

    private static ExpedicaoFiltro orcamento(String minimo) {
        return new ExpedicaoFiltro(null, null, null, null, new BigDecimal(minimo), null, null);
    }

    private String recusa(ExpedicaoFiltro filtro) {
        return assertThrows(IllegalArgumentException.class,
                () -> executar(servico -> servico.listar(filtro, PageRequest.of(0, 20)))).getMessage();
    }

    private static List<String> denominacoes(ExpedicaoDetalhe detalhe) {
        return detalhe.setores().stream().map(SetorResumo::denominacao).toList();
    }

    private <T> T executar(Function<ExpedicaoService, T> operacao) {
        return transacao(em -> operacao.apply(servico(em)));
    }

    private void remover(Long id) {
        transacao(em -> {
            servico(em).remover(id);
            return null;
        });
    }

    private ExpedicaoService servico(EntityManager em) {
        JpaRepositoryFactory repositorios = new JpaRepositoryFactory(em);
        return new ExpedicaoService(CenarioExpedicao.repositorio(em), repositorios.getRepository(CavernaRepository.class),
                repositorios.getRepository(SetorRepository.class), new ExpedicaoMapperImpl(new CavernaMapperImpl()));
    }

    private ExpedicaoService servicoTransacional() {
        ProxyFactory proxy = new ProxyFactory(servico(SharedEntityManagerCreator.createSharedEntityManager(fabrica())));
        proxy.addAdvice(new TransactionInterceptor((TransactionManager) new JpaTransactionManager(fabrica()),
                new AnnotationTransactionAttributeSource()));
        return (ExpedicaoService) proxy.getProxy();
    }

    private long contar(EntityManager em, String tabela, String coluna, Long valor) {
        return ((Number) em.createNativeQuery("select count(*) from {h-schema}" + tabela + " where " + coluna + " = ?")
                .setParameter(1, valor)
                .getSingleResult()).longValue();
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

    private record Gruta(Long id, Long entrada, Long salao, Long galeria) {
    }
}
