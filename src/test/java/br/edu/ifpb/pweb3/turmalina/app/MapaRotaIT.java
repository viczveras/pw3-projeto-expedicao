package br.edu.ifpb.pweb3.turmalina.app;

import br.edu.ifpb.pweb3.turmalina.dominio.Caverna;
import br.edu.ifpb.pweb3.turmalina.dominio.Expedicao;
import br.edu.ifpb.pweb3.turmalina.dominio.PlanoSeguranca;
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
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MapaRotaIT {

    private static final String URI = "/api/expedicoes/{id}/plano-seguranca/mapa";
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};
    private static final byte[] PDF = "%PDF-1.7 mapa".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager em;

    @Autowired
    private TransactionTemplate transacao;

    private Long expedicaoId;
    private Long cavernaId;

    @BeforeEach
    void criarExpedicao() {
        transacao.executeWithoutResult(status -> {
            String codigo = "MAPA-" + UUID.randomUUID().toString().substring(0, 12);
            Caverna caverna = new Caverna("Gruta do mapa", codigo, "Cabaceiras", UnidadeFederativa.PB,
                    new Localizacao(new BigDecimal("-7.489512"), new BigDecimal("-36.287431"),
                            DatumGeodesico.SIRGAS_2000));
            em.persist(caverna);
            LocalDateTime inicio = LocalDateTime.of(2026, 12, 10, 7, 0);
            Expedicao expedicao = new Expedicao(codigo, "Expedição do mapa", "Testar o mapa de rota", caverna,
                    inicio, inicio.plusDays(2), new BigDecimal("1000.00"), 5,
                    new PlanoSeguranca("Sair pela entrada", "Portão", 30, "83999990000", false));
            em.persist(expedicao);
            cavernaId = caverna.getId();
            expedicaoId = expedicao.getId();
        });
    }

    @AfterEach
    void removerExpedicao() {
        transacao.executeWithoutResult(status -> {
            em.remove(em.find(Expedicao.class, expedicaoId));
            em.remove(em.find(Caverna.class, cavernaId));
        });
    }

    @Test
    void gravaSubstituiEBaixaOMapa() throws Exception {
        mockMvc.perform(envio(expedicaoId, PNG).with(perfil("PESQUISADOR"))).andExpect(status().isNoContent());
        mockMvc.perform(get(URI, expedicaoId).with(perfil("CONSULTA")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"mapa-rota-expedicao-" + expedicaoId + ".png\""))
                .andExpect(content().bytes(PNG));

        mockMvc.perform(envio(expedicaoId, PDF).with(perfil("ADMINISTRADOR"))).andExpect(status().isNoContent());
        mockMvc.perform(get(URI, expedicaoId).with(perfil("CONSULTA")))
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(PDF));
    }

    @Test
    void recusaTipoNaoPermitidoMesmoComNomeETipoDeImagem() throws Exception {
        byte[] texto = "<script>".getBytes(StandardCharsets.US_ASCII);

        mockMvc.perform(envio(expedicaoId, texto).with(perfil("PESQUISADOR")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("O mapa deve ser um arquivo PNG, JPEG ou PDF."));
        mockMvc.perform(get(URI, expedicaoId).with(perfil("CONSULTA"))).andExpect(status().isNotFound());
    }

    @Test
    void recusaArquivoVazioOuAusente() throws Exception {
        mockMvc.perform(envio(expedicaoId, new byte[0]).with(perfil("PESQUISADOR")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("O arquivo do mapa está vazio."));
        mockMvc.perform(multipart(HttpMethod.PUT, URI, expedicaoId).with(perfil("PESQUISADOR")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("O parâmetro obrigatório 'arquivo' não foi enviado."));
    }

    @Test
    void responde404ParaExpedicaoInexistenteOuSemMapa() throws Exception {
        mockMvc.perform(envio(Long.MAX_VALUE, PNG).with(perfil("PESQUISADOR"))).andExpect(status().isNotFound());
        mockMvc.perform(get(URI, Long.MAX_VALUE).with(perfil("CONSULTA"))).andExpect(status().isNotFound());
        mockMvc.perform(get(URI, expedicaoId).with(perfil("CONSULTA")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("A expedição " + expedicaoId + " não tem mapa de rota."));
    }

    @Test
    void exigeAutenticacaoEPerfilDeEscrita() throws Exception {
        mockMvc.perform(envio(expedicaoId, PNG)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(URI, expedicaoId)).andExpect(status().isUnauthorized());
        mockMvc.perform(envio(expedicaoId, PNG).with(perfil("CONSULTA"))).andExpect(status().isForbidden());
    }

    @Test
    void mantemOMapaDeExpedicaoEncerrada() throws Exception {
        mockMvc.perform(envio(expedicaoId, PNG).with(perfil("PESQUISADOR"))).andExpect(status().isNoContent());
        transacao.executeWithoutResult(status -> em.find(Expedicao.class, expedicaoId).cancelar(false));

        mockMvc.perform(envio(expedicaoId, PDF).with(perfil("PESQUISADOR")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value("Expedição CANCELADA não permite alterar o mapa de rota"));
        mockMvc.perform(get(URI, expedicaoId).with(perfil("CONSULTA")))
                .andExpect(status().isOk())
                .andExpect(content().bytes(PNG));
    }

    @Test
    void recusaCorpoQueNaoEMultipart() throws Exception {
        mockMvc.perform(put(URI, expedicaoId).with(perfil("PESQUISADOR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnsupportedMediaType());
    }

    private static MockHttpServletRequestBuilder envio(Long id, byte[] conteudo) {
        return multipart(HttpMethod.PUT, URI, id)
                .file(new MockMultipartFile("arquivo", "mapa.png", MediaType.IMAGE_PNG_VALUE, conteudo));
    }

    private static RequestPostProcessor perfil(String perfil) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + perfil));
    }
}
