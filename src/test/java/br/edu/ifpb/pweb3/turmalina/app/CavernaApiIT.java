package br.edu.ifpb.pweb3.turmalina.app;

import br.edu.ifpb.pweb3.turmalina.dominio.Caverna;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.DatumGeodesico;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.UnidadeFederativa;
import br.edu.ifpb.pweb3.turmalina.dominio.valor.Localizacao;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CavernaApiIT {

    private static final String URI = "/api/cavernas";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager em;

    @Autowired
    private TransactionTemplate transacao;

    private String codigo;
    private Long cavernaId;

    @BeforeEach
    void criarCaverna() {
        codigo = "API-" + UUID.randomUUID().toString().substring(0, 12);
        cavernaId = transacao.execute(status -> {
            Caverna caverna = new Caverna("Gruta da API", codigo, "Cabaceiras", UnidadeFederativa.PB,
                    new Localizacao(new BigDecimal("-7.489512"), new BigDecimal("-36.287431"),
                            DatumGeodesico.SIRGAS_2000));
            em.persist(caverna);
            return caverna.getId();
        });
    }

    @AfterEach
    void removerCaverna() {
        transacao.executeWithoutResult(status -> excluirNoBanco());
    }

    @Test
    void responde409QuandoOutraOperacaoRemoveAntesDoDelete() throws Exception {
        assertEquals(409, statusComRemocaoSimultanea(delete(URI + "/{id}", cavernaId)));
    }

    @Test
    void responde409QuandoOutraOperacaoRemoveAntesDoPut() throws Exception {
        String corpo = """
                {"nomeOficial": "Novo nome", "codigoCadastroAmbiental": "%s", "municipio": "Cabaceiras", "uf": "PB",
                 "localizacao": {"latitude": -7.489512, "longitude": -36.287431, "datum": "SIRGAS_2000"}}
                """.formatted(codigo);

        assertEquals(409, statusComRemocaoSimultanea(put(URI + "/{id}", cavernaId)
                .contentType(MediaType.APPLICATION_JSON).content(corpo)));
    }

    @Test
    void recusaPaginaAlemDoLimite() throws Exception {
        for (String consulta : new String[]{"page=2147483647&size=2000", "page=2147483647&size=2"}) {
            mockMvc.perform(get(URI + "?" + consulta).with(perfil("CONSULTA")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensagem").value("A página solicitada está além do limite permitido."));
        }
        mockMvc.perform(get(URI + "?page=2147483647&size=1").with(perfil("CONSULTA")))
                .andExpect(status().isOk());
    }

    private int statusComRemocaoSimultanea(MockHttpServletRequestBuilder requisicao) throws Exception {
        CompletableFuture<Integer> resposta = transacao.execute(status -> {
            excluirNoBanco();
            CompletableFuture<Integer> emAndamento = CompletableFuture.supplyAsync(() -> executar(requisicao));
            aguardarBloqueio();
            return emAndamento;
        });
        return resposta.get(30, TimeUnit.SECONDS);
    }

    private int executar(MockHttpServletRequestBuilder requisicao) {
        try {
            return mockMvc.perform(requisicao.with(perfil("PESQUISADOR"))).andReturn().getResponse().getStatus();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void aguardarBloqueio() {
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        boolean bloqueada = false;
        while (!bloqueada && System.nanoTime() < limite) {
            bloqueada = (Boolean) em.createNativeQuery("""
                    select exists (select 1 from pg_locks
                                   where not granted and pg_backend_pid() = any(pg_blocking_pids(pid)))
                    """).getSingleResult();
        }
        assertTrue(bloqueada, "a requisição deveria aguardar a remoção em andamento");
    }

    private void excluirNoBanco() {
        em.createNativeQuery("delete from caverna where id = :id").setParameter("id", cavernaId).executeUpdate();
    }

    private static RequestPostProcessor perfil(String perfil) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + perfil));
    }
}
