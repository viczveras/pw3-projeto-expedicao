package br.edu.ifpb.pweb3.turmalina.controller;

import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoExpedicao;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.UnidadeFederativa;
import br.edu.ifpb.pweb3.turmalina.dto.caverna.CavernaResumo;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoAtualizacao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoCriacao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoDetalhe;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoFiltro;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoResumo;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.PlanoSegurancaDados;
import br.edu.ifpb.pweb3.turmalina.exception.ConflitoException;
import br.edu.ifpb.pweb3.turmalina.exception.RecursoNaoEncontradoException;
import br.edu.ifpb.pweb3.turmalina.service.ExpedicaoService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExpedicaoController.class)
@AutoConfigureMockMvc(addFilters = false)
class ExpedicaoControllerTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 10, 5, 7, 0);
    private static final LocalDateTime TERMINO = LocalDateTime.of(2026, 10, 9, 18, 0);
    private static final PlanoSegurancaDados PLANO = new PlanoSegurancaDados("Retornar pela galeria principal",
            "Portaria do parque", 120, "83999990000", true);
    private static final String DADOS = """
            "titulo": "Levantamento da fauna", "objetivo": "Registrar a fauna dos salões",
            "inicioPrevisto": "2026-10-05T07:00:00", "terminoPrevisto": "2026-10-09T18:00:00",
            "orcamentoAprovado": 12000.00, "maxParticipantes": 5, "setorIds": [2, 3],
            "planoSeguranca": {
                "procedimentosEvacuacao": "Retornar pela galeria principal",
                "pontoEncontroExterno": "Portaria do parque", "tempoMaximoSemComunicacaoMin": 120,
                "telefoneEmergencia": "83999990000", "necessitaEquipeMedica": true}
            """;
    private static final String CRIACAO = "{\"codigo\": \"EXP-2026-01\", \"cavernaId\": 1, " + DADOS + "}";
    private static final String ATUALIZACAO = "{" + DADOS + "}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ExpedicaoService servico;

    @Test
    void criaComStatus201ELocation() throws Exception {
        when(servico.criar(any())).thenReturn(detalhe());

        mvc.perform(post("/api/expedicoes").contentType(MediaType.APPLICATION_JSON).content(CRIACAO))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/expedicoes/7"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.situacao").value("PLANEJADA"))
                .andExpect(jsonPath("$.inicioPrevisto").value("2026-10-05T07:00:00"))
                .andExpect(jsonPath("$.caverna.nomeOficial").value("Gruta de teste"))
                .andExpect(jsonPath("$.planoSeguranca.pontoEncontroExterno").value("Portaria do parque"))
                .andExpect(jsonPath("$.planoSeguranca.mapaRota").doesNotExist())
                .andExpect(jsonPath("$.setores").value(empty()));

        verify(servico).criar(new ExpedicaoCriacao("EXP-2026-01", "Levantamento da fauna",
                "Registrar a fauna dos salões", 1L, INICIO, TERMINO, new BigDecimal("12000.00"), 5, Set.of(2L, 3L),
                PLANO));
    }

    @Test
    void ignoraCamposControladosPelaAplicacao() throws Exception {
        when(servico.criar(any())).thenReturn(detalhe());
        String comExtras = CRIACAO.replaceFirst("\\{", "{\"id\": 99, \"situacao\": \"CONCLUIDA\", "
                + "\"custoRealizado\": 1, \"cancelamentoEmergencial\": true, ");

        mvc.perform(post("/api/expedicoes").contentType(MediaType.APPLICATION_JSON).content(comExtras))
                .andExpect(status().isCreated());

        verify(servico).criar(new ExpedicaoCriacao("EXP-2026-01", "Levantamento da fauna",
                "Registrar a fauna dos salões", 1L, INICIO, TERMINO, new BigDecimal("12000.00"), 5, Set.of(2L, 3L),
                PLANO));
    }

    @Test
    void recusaCriacaoInvalidaIdentificandoOsCampos() throws Exception {
        String invalida = CRIACAO.replace("EXP-2026-01", " ").replace("12000.00", "-1")
                .replace("\"tempoMaximoSemComunicacaoMin\": 120", "\"tempoMaximoSemComunicacaoMin\": 0")
                .replace("[2, 3]", "[0]");

        erro(mvc.perform(post("/api/expedicoes").contentType(MediaType.APPLICATION_JSON).content(invalida)),
                400, "Bad Request", "/api/expedicoes")
                .andExpect(jsonPath("$.campos[*].campo").value(contains("codigo", "orcamentoAprovado",
                        "planoSeguranca.tempoMaximoSemComunicacaoMin", "setorIds[]")));
        verifyNoInteractions(servico);
    }

    @Test
    void recusaCorpoVazioNoPost() throws Exception {
        erro(mvc.perform(post("/api/expedicoes").contentType(MediaType.APPLICATION_JSON).content("{}")),
                400, "Bad Request", "/api/expedicoes")
                .andExpect(jsonPath("$.campos[*].campo").value(contains("cavernaId", "codigo", "inicioPrevisto",
                        "maxParticipantes", "objetivo", "orcamentoAprovado", "planoSeguranca", "setorIds",
                        "terminoPrevisto", "titulo")));
        verifyNoInteractions(servico);
    }

    @Test
    void recusaJsonMalformadoETipoIncompativel() throws Exception {
        erro(mvc.perform(post("/api/expedicoes").contentType(MediaType.APPLICATION_JSON).content("{\"codigo\":")),
                400, "Bad Request", "/api/expedicoes");
        erro(mvc.perform(post("/api/expedicoes").contentType(MediaType.APPLICATION_JSON)
                .content(CRIACAO.replace("2026-10-05T07:00:00", "05/10/2026"))), 400, "Bad Request", "/api/expedicoes")
                .andExpect(jsonPath("$.campos[*].campo").value(contains("inicioPrevisto")));
        verifyNoInteractions(servico);
    }

    @Test
    void recusaConteudoQueNaoSejaJson() throws Exception {
        erro(mvc.perform(post("/api/expedicoes").contentType(MediaType.TEXT_PLAIN).content(CRIACAO)),
                415, "Unsupported Media Type", "/api/expedicoes");
        verifyNoInteractions(servico);
    }

    @Test
    void devolveOsErrosDoServicoNaCriacao() throws Exception {
        when(servico.criar(any()))
                .thenThrow(new ConflitoException("Já existe expedição com o código EXP-2026-01."))
                .thenThrow(new RecursoNaoEncontradoException("Caverna 1 não encontrada."))
                .thenThrow(new IllegalArgumentException("O setor Entrada não pertence à caverna da expedição"));

        erro(criar(), 409, "Conflict", "/api/expedicoes")
                .andExpect(jsonPath("$.mensagem").value("Já existe expedição com o código EXP-2026-01."));
        erro(criar(), 404, "Not Found", "/api/expedicoes")
                .andExpect(jsonPath("$.mensagem").value("Caverna 1 não encontrada."));
        erro(criar(), 400, "Bad Request", "/api/expedicoes")
                .andExpect(jsonPath("$.mensagem").value("O setor Entrada não pertence à caverna da expedição"));
    }

    @Test
    void naoExpoeDetalhesDeErroInesperado() throws Exception {
        when(servico.criar(any())).thenThrow(new RuntimeException("select senha from usuario"));

        erro(criar(), 500, "Internal Server Error", "/api/expedicoes")
                .andExpect(jsonPath("$.mensagem").value("Erro interno no servidor."))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void listaPaginadoOrdenandoPeloInicioPrevisto() throws Exception {
        ExpedicaoResumo resumo = new ExpedicaoResumo(7L, "EXP-2026-01", "Levantamento da fauna",
                SituacaoExpedicao.PLANEJADA, INICIO, TERMINO, new BigDecimal("12000.00"), 1L, "Gruta de teste");
        when(servico.listar(any(), any())).thenReturn(new PageImpl<>(List.of(resumo), PageRequest.of(0, 20), 1));

        mvc.perform(get("/api/expedicoes"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content[0].codigo").value("EXP-2026-01"))
                .andExpect(jsonPath("$.content[0].cavernaNome").value("Gruta de teste"))
                .andExpect(jsonPath("$.content[0].objetivo").doesNotExist())
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        assertEquals(PageRequest.of(0, 20, Sort.by("inicioPrevisto")), paginacaoRecebida());
    }

    @Test
    void repassaPaginaTamanhoEOrdenacao() throws Exception {
        when(servico.listar(any(), any())).thenReturn(new PageImpl<>(List.of(), PageRequest.of(2, 5), 0));

        mvc.perform(get("/api/expedicoes?page=2&size=5&sort=orcamentoAprovado,desc")).andExpect(status().isOk());

        assertEquals(PageRequest.of(2, 5, Sort.by(Sort.Direction.DESC, "orcamentoAprovado")), paginacaoRecebida());
    }

    @Test
    void recusaOrdenacaoNaoPermitida() throws Exception {
        when(servico.listar(any(), any()))
                .thenThrow(new IllegalArgumentException("Não é possível ordenar pela propriedade 'senha'."));

        erro(mvc.perform(get("/api/expedicoes?sort=senha")), 400, "Bad Request", "/api/expedicoes")
                .andExpect(jsonPath("$.mensagem").value("Não é possível ordenar pela propriedade 'senha'."));
    }

    @Test
    void repassaTodosOsFiltros() throws Exception {
        when(servico.listar(any(), any())).thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        mvc.perform(get("/api/expedicoes?situacao=AUTORIZADA&inicioDe=2026-10-01&inicioAte=2026-10-31&cavernaId=3"
                + "&orcamentoMinimo=1500.50&participanteId=9&participanteNome=Ana")).andExpect(status().isOk());

        assertEquals(new ExpedicaoFiltro(SituacaoExpedicao.AUTORIZADA, LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 31), 3L, new BigDecimal("1500.50"), 9L, "Ana"), filtroRecebido());
    }

    @Test
    void filtrosAusentesOuVaziosNaoSaoInformados() throws Exception {
        when(servico.listar(any(), any())).thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));
        ExpedicaoFiltro vazio = new ExpedicaoFiltro(null, null, null, null, null, null, null);

        mvc.perform(get("/api/expedicoes")).andExpect(status().isOk());
        assertEquals(vazio, filtroRecebido());

        clearInvocations(servico);
        mvc.perform(get("/api/expedicoes?situacao=&inicioDe=&inicioAte=&cavernaId=&orcamentoMinimo=&participanteId=")
                .param("participanteNome", " ")).andExpect(status().isOk());
        assertEquals(vazio, filtroRecebido());
    }

    @Test
    void recusaFiltroComTipoInvalido() throws Exception {
        for (String parametro : List.of("situacao=ABERTA", "inicioDe=01/10/2026", "inicioAte=31/10/2026",
                "inicioAte=2026-02-30", "cavernaId=abc", "orcamentoMinimo=mil", "participanteId=1.5")) {
            String nome = parametro.substring(0, parametro.indexOf('='));
            String valor = parametro.substring(parametro.indexOf('=') + 1);
            erro(mvc.perform(get("/api/expedicoes?" + parametro)), 400, "Bad Request", "/api/expedicoes")
                    .andExpect(jsonPath("$.mensagem")
                            .value("O parâmetro '" + nome + "' recebeu um valor inválido: '" + valor + "'."));
        }
        verifyNoInteractions(servico);
    }

    @Test
    void consultaPorId() throws Exception {
        when(servico.buscar(7L)).thenReturn(detalhe());

        mvc.perform(get("/api/expedicoes/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("EXP-2026-01"))
                .andExpect(jsonPath("$.possuiRelatorioFinal").value(false));
    }

    @Test
    void devolve404QuandoNaoExisteE400QuandoOIdNaoENumero() throws Exception {
        when(servico.buscar(999L)).thenThrow(new RecursoNaoEncontradoException("Expedição 999 não encontrada."));

        erro(mvc.perform(get("/api/expedicoes/999")), 404, "Not Found", "/api/expedicoes/999")
                .andExpect(jsonPath("$.mensagem").value("Expedição 999 não encontrada."));
        erro(mvc.perform(get("/api/expedicoes/abc")), 400, "Bad Request", "/api/expedicoes/abc");
    }

    @Test
    void atualizaComStatus200() throws Exception {
        when(servico.atualizar(eq(7L), any())).thenReturn(detalhe());

        mvc.perform(put("/api/expedicoes/7").contentType(MediaType.APPLICATION_JSON).content(ATUALIZACAO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));

        verify(servico).atualizar(7L, new ExpedicaoAtualizacao("Levantamento da fauna", "Registrar a fauna dos salões",
                INICIO, TERMINO, new BigDecimal("12000.00"), 5, Set.of(2L, 3L), PLANO));
    }

    @Test
    void recusaAtualizacaoInvalidaIdentificandoOsCampos() throws Exception {
        erro(mvc.perform(put("/api/expedicoes/7").contentType(MediaType.APPLICATION_JSON).content("{}")),
                400, "Bad Request", "/api/expedicoes/7")
                .andExpect(jsonPath("$.campos[*].campo").value(contains("inicioPrevisto", "maxParticipantes",
                        "objetivo", "orcamentoAprovado", "planoSeguranca", "setorIds", "terminoPrevisto", "titulo")));
        verifyNoInteractions(servico);
    }

    @Test
    void devolveOsErrosDoServicoNaAtualizacao() throws Exception {
        when(servico.atualizar(eq(7L), any()))
                .thenThrow(new RecursoNaoEncontradoException("Expedição 7 não encontrada."))
                .thenThrow(new IllegalStateException("Expedição CONCLUIDA não pode ser alterada"));

        erro(atualizar(), 404, "Not Found", "/api/expedicoes/7");
        erro(atualizar(), 409, "Conflict", "/api/expedicoes/7")
                .andExpect(jsonPath("$.mensagem").value("Expedição CONCLUIDA não pode ser alterada"));
    }

    @Test
    void removeComStatus204SemCorpo() throws Exception {
        mvc.perform(delete("/api/expedicoes/7"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(servico).remover(7L);
    }

    @Test
    void devolveOsErrosDoServicoNaRemocao() throws Exception {
        doThrow(new RecursoNaoEncontradoException("Expedição 999 não encontrada.")).when(servico).remover(999L);
        doThrow(new ConflitoException("A expedição 7 tem coletas e não pode ser removida.")).when(servico).remover(7L);

        erro(mvc.perform(delete("/api/expedicoes/999")), 404, "Not Found", "/api/expedicoes/999");
        erro(mvc.perform(delete("/api/expedicoes/7")), 409, "Conflict", "/api/expedicoes/7")
                .andExpect(jsonPath("$.mensagem").value("A expedição 7 tem coletas e não pode ser removida."));
    }

    @Test
    void responde409QuandoParteDaExpedicaoFoiRemovidaPorOutraOperacao() throws Exception {
        EntityNotFoundException ausente = new EntityNotFoundException("PlanoSeguranca 15");
        doThrow(new JpaObjectRetrievalFailureException(ausente)).when(servico).remover(7L);
        doThrow(ausente).when(servico).remover(8L);

        for (String uri : List.of("/api/expedicoes/7", "/api/expedicoes/8")) {
            erro(mvc.perform(delete(uri)), 409, "Conflict", uri)
                    .andExpect(jsonPath("$.mensagem")
                            .value("O registro foi alterado ou removido por outra operação."));
        }
    }

    @Test
    void recusaMetodoNaoMapeado() throws Exception {
        erro(mvc.perform(delete("/api/expedicoes")), 405, "Method Not Allowed", "/api/expedicoes");
        verifyNoInteractions(servico);
    }

    private ResultActions criar() throws Exception {
        return mvc.perform(post("/api/expedicoes").contentType(MediaType.APPLICATION_JSON).content(CRIACAO));
    }

    private ResultActions atualizar() throws Exception {
        return mvc.perform(put("/api/expedicoes/7").contentType(MediaType.APPLICATION_JSON).content(ATUALIZACAO));
    }

    private static ResultActions erro(ResultActions resposta, int status, String erro, String caminho)
            throws Exception {
        return resposta.andExpect(status().is(status))
                .andExpect(jsonPath("$.instante").isNotEmpty())
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.erro").value(erro))
                .andExpect(jsonPath("$.mensagem").isNotEmpty())
                .andExpect(jsonPath("$.caminho").value(caminho))
                .andExpect(jsonPath("$.campos").isArray());
    }

    private Pageable paginacaoRecebida() {
        ArgumentCaptor<Pageable> paginacao = ArgumentCaptor.forClass(Pageable.class);
        verify(servico).listar(any(), paginacao.capture());
        return paginacao.getValue();
    }

    private ExpedicaoFiltro filtroRecebido() {
        ArgumentCaptor<ExpedicaoFiltro> filtro = ArgumentCaptor.forClass(ExpedicaoFiltro.class);
        verify(servico).listar(filtro.capture(), any());
        return filtro.getValue();
    }

    private static ExpedicaoDetalhe detalhe() {
        return new ExpedicaoDetalhe(7L, "EXP-2026-01", "Levantamento da fauna", "Registrar a fauna dos salões",
                SituacaoExpedicao.PLANEJADA, false, INICIO, TERMINO, new BigDecimal("12000.00"), BigDecimal.ZERO, 5,
                new CavernaResumo(1L, "Gruta de teste", "CAV-001", "Cabaceiras", UnidadeFederativa.PB, true),
                List.of(), PLANO, List.of(), false);
    }
}
