package br.edu.ifpb.pweb3.turmalina.app;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.support.TransactionTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.edu.ifpb.pweb3.turmalina.dominio.AutorizacaoAmbiental;
import br.edu.ifpb.pweb3.turmalina.dominio.Caverna;
import br.edu.ifpb.pweb3.turmalina.dominio.Expedicao;
import br.edu.ifpb.pweb3.turmalina.dominio.Pesquisador;
import br.edu.ifpb.pweb3.turmalina.dominio.Pessoa;
import br.edu.ifpb.pweb3.turmalina.dominio.PlanoSeguranca;
import br.edu.ifpb.pweb3.turmalina.dominio.Usuario;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.DatumGeodesico;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.PapelParticipante;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.Perfil;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoAutorizacao;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.Titulacao;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.UnidadeFederativa;
import br.edu.ifpb.pweb3.turmalina.dominio.valor.Endereco;
import br.edu.ifpb.pweb3.turmalina.dominio.valor.Localizacao;
import br.edu.ifpb.pweb3.turmalina.dto.auth.LoginEntrada;
import br.edu.ifpb.pweb3.turmalina.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ExpedicaoFiltroIT {

    private static final String LOGIN_TESTE = "filtro_consulta_it";
    private static final String SENHA_TESTE = "SenhaSegura@2026";
    private static final List<String> CODIGOS_EXPEDICAO = List.of("FLT-2026-001", "FLT-2026-002", "FLT-2026-003");
    private static final List<String> CODIGOS_CAVERNA = List.of("CANIE-FILTRO-001", "CANIE-FILTRO-002");
    private static final List<String> CPFS_PARTICIPANTES = List.of("11144477735", "52998224725");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @PersistenceContext
    private EntityManager em;

    private String token;
    private Long cavernaComExpedicoesId;
    private Long cavernaSemExpedicoesId;
    private Long pesquisadorAnaId;
    private Long pessoaCaioId;

    @BeforeEach
    void prepararCenario() throws Exception {
        limparCenario();

        transactionTemplate.executeWithoutResult(status -> {
            LocalDate hoje = LocalDate.now();
            usuarioRepository.save(new Usuario(LOGIN_TESTE, passwordEncoder.encode(SENHA_TESTE), Perfil.CONSULTA));

            Caverna caverna1 = new Caverna("Gruta Filtro Alpha", "CANIE-FILTRO-001", "Cabaceiras",
                    UnidadeFederativa.PB,
                    new Localizacao(new BigDecimal("-7.400000"), new BigDecimal("-36.200000"), DatumGeodesico.SIRGAS_2000));
            Caverna caverna2 = new Caverna("Abismo Filtro Vazio", "CANIE-FILTRO-002", "Boqueirão",
                    UnidadeFederativa.PB,
                    new Localizacao(new BigDecimal("-7.450000"), new BigDecimal("-36.250000"), DatumGeodesico.SIRGAS_2000));
            em.persist(caverna1);
            em.persist(caverna2);

            Endereco endereco = new Endereco("Rua Teste", "10", null, "Centro",
                    "João Pessoa", UnidadeFederativa.PB, "58000-000");
            Pesquisador ana = new Pesquisador("Ana Filtro Lima", "111.444.777-35", LocalDate.of(1990, 5, 10),
                    "ana.filtro@exemplo.org", "83988880001", endereco, "IFPB-F01", "Geologia",
                    Titulacao.DOUTORADO, new BigDecimal("200.00"));
            Pessoa caio = new Pessoa("Caio Filtro Souza", "529.982.247-25", LocalDate.of(1993, 8, 20),
                    "caio.filtro@exemplo.org", "83988880002", endereco);
            em.persist(ana);
            em.persist(caio);

            Expedicao exp1 = new Expedicao("FLT-2026-001", "Expedição Planejada Outubro",
                    "Objetivo 1", caverna1,
                    LocalDateTime.of(2026, 10, 5, 8, 0), LocalDateTime.of(2026, 10, 8, 17, 0),
                    new BigDecimal("15000.00"), 4,
                    new PlanoSeguranca("Rota 1", "Base 1", 60, "83999990001", true));
            exp1.adicionarParticipante(ana, PapelParticipante.COORDENADOR, new BigDecimal("200.00"), 4);

            Expedicao exp2 = new Expedicao("FLT-2026-002", "Expedição Autorizada Novembro",
                    "Objetivo 2", caverna1,
                    LocalDateTime.of(2026, 11, 10, 8, 0), LocalDateTime.of(2026, 11, 14, 17, 0),
                    new BigDecimal("25000.00"), 4,
                    new PlanoSeguranca("Rota 2", "Base 2", 60, "83999990002", true));
            exp2.registrarAutorizacao(new AutorizacaoAmbiental("AUT-FLT-002", "SUDEMA",
                    hoje.minusDays(5), hoje.plusMonths(3), SituacaoAutorizacao.VIGENTE,
                    "%PDF".getBytes(StandardCharsets.UTF_8)));
            exp2.adicionarParticipante(ana, PapelParticipante.COORDENADOR, new BigDecimal("200.00"), 4);
            exp2.adicionarParticipante(caio, PapelParticipante.APOIO_TECNICO, new BigDecimal("150.00"), 4);
            exp2.autorizar(hoje);

            Expedicao exp3 = new Expedicao("FLT-2026-003", "Expedição Em Andamento Dezembro",
                    "Objetivo 3", caverna1,
                    LocalDateTime.of(2026, 12, 1, 8, 0), LocalDateTime.of(2026, 12, 5, 17, 0),
                    new BigDecimal("40000.00"), 4,
                    new PlanoSeguranca("Rota 3", "Base 3", 60, "83999990003", true));
            exp3.registrarAutorizacao(new AutorizacaoAmbiental("AUT-FLT-003", "ICMBio",
                    hoje.minusDays(5), hoje.plusMonths(3), SituacaoAutorizacao.VIGENTE,
                    "%PDF".getBytes(StandardCharsets.UTF_8)));
            exp3.adicionarParticipante(caio, PapelParticipante.COORDENADOR, new BigDecimal("150.00"), 4);
            exp3.autorizar(hoje);
            exp3.iniciar();

            em.persist(exp1);
            em.persist(exp2);
            em.persist(exp3);
            em.flush();

            cavernaComExpedicoesId = caverna1.getId();
            cavernaSemExpedicoesId = caverna2.getId();
            pesquisadorAnaId = ana.getId();
            pessoaCaioId = caio.getId();
        });

        token = autenticar();
    }

    @AfterEach
    void limparCenario() {
        transactionTemplate.executeWithoutResult(status -> {
            em.createQuery("delete from Participacao p where p.expedicao.codigo in :codigos")
                    .setParameter("codigos", CODIGOS_EXPEDICAO)
                    .executeUpdate();
            em.createQuery("select e from Expedicao e where e.codigo in :codigos", Expedicao.class)
                    .setParameter("codigos", CODIGOS_EXPEDICAO)
                    .getResultList()
                    .forEach(em::remove);
            em.flush();
            em.createQuery("select c from Caverna c where c.codigoCadastroAmbiental in :codigos", Caverna.class)
                    .setParameter("codigos", CODIGOS_CAVERNA)
                    .getResultList()
                    .forEach(em::remove);
            em.flush();
            em.createQuery("select p from Pessoa p where p.cpf in :cpfs", Pessoa.class)
                    .setParameter("cpfs", CPFS_PARTICIPANTES)
                    .getResultList()
                    .forEach(em::remove);
            usuarioRepository.findByLogin(LOGIN_TESTE).ifPresent(usuarioRepository::delete);
        });
    }

    @Test
    void deveListarTodasOrdenadasPorInicioPrevistoQuandoSemFiltros() throws Exception {
        mockMvc.perform(get("/api/expedicoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.content[*].codigo",
                        contains("FLT-2026-001", "FLT-2026-002", "FLT-2026-003")));
    }

    @Test
    void deveFiltrarPorSituacao() throws Exception {
        mockMvc.perform(get("/api/expedicoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .param("situacao", "EM_ANDAMENTO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].codigo").value("FLT-2026-003"));
    }

    @Test
    void deveFiltrarPorPeriodoEOrçamentoMinimoCombinados() throws Exception {
        mockMvc.perform(get("/api/expedicoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .param("inicioDe", "2026-10-01")
                        .param("inicioAte", "2026-11-30")
                        .param("orcamentoMinimo", "20000.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].codigo").value("FLT-2026-002"));
    }

    @Test
    void deveFiltrarPorParticipanteIdENomeParcialSemDuplicar() throws Exception {
        mockMvc.perform(get("/api/expedicoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .param("participanteId", pesquisadorAnaId.toString())
                        .param("participanteNome", "ana filtro"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[*].codigo",
                        contains("FLT-2026-001", "FLT-2026-002")));

        mockMvc.perform(get("/api/expedicoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .param("participanteId", pessoaCaioId.toString())
                        .param("situacao", "AUTORIZADA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].codigo").value("FLT-2026-002"));
    }

    @Test
    void deveRetornarPaginaVaziaParaCavernaSemExpedicoes() throws Exception {
        mockMvc.perform(get("/api/expedicoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .param("cavernaId", cavernaSemExpedicoesId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void deveRetornar400QuandoParametroDeFiltroForInvalido() throws Exception {
        mockMvc.perform(get("/api/expedicoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .param("situacao", "SITUACAO_INEXISTENTE"))
                .andExpect(status().isBadRequest());
    }

    private String autenticar() throws Exception {
        String corpo = objectMapper.writeValueAsString(new LoginEntrada(LOGIN_TESTE, SENHA_TESTE));
        MvcResult resultado = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(resultado.getResponse().getContentAsString());
        return json.get("token").asText();
    }
}