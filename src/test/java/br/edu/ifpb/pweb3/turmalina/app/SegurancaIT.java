package br.edu.ifpb.pweb3.turmalina.app;

import java.math.BigDecimal;
import java.util.List;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.edu.ifpb.pweb3.turmalina.dominio.Usuario;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.DatumGeodesico;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.Perfil;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.UnidadeFederativa;
import br.edu.ifpb.pweb3.turmalina.dto.auth.LoginEntrada;
import br.edu.ifpb.pweb3.turmalina.dto.caverna.CavernaEntrada;
import br.edu.ifpb.pweb3.turmalina.dto.caverna.LocalizacaoDados;
import br.edu.ifpb.pweb3.turmalina.repository.UsuarioRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SegurancaIT {

    private static final String LOGIN_ADMIN = "sec_admin_it";
    private static final String LOGIN_PESQUISADOR = "sec_pesquisador_it";
    private static final String LOGIN_CONSULTA = "sec_consulta_it";
    private static final String SENHA_PADRAO = "SenhaSegura@2026";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void prepararUsuarios() {
        limparUsuariosDeTeste();
        String hash = passwordEncoder.encode(SENHA_PADRAO);
        usuarioRepository.saveAll(List.of(
                new Usuario(LOGIN_ADMIN, hash, Perfil.ADMINISTRADOR),
                new Usuario(LOGIN_PESQUISADOR, hash, Perfil.PESQUISADOR),
                new Usuario(LOGIN_CONSULTA, hash, Perfil.CONSULTA)));
    }

    @AfterEach
    void limparUsuariosDeTeste() {
        List.of(LOGIN_ADMIN, LOGIN_PESQUISADOR, LOGIN_CONSULTA)
                .forEach(login -> usuarioRepository.findByLogin(login).ifPresent(usuarioRepository::delete));
    }

    @Test
    void deveAutenticarComCredenciaisValidasERetornarTokenBearer() throws Exception {
        String corpo = objectMapper.writeValueAsString(new LoginEntrada(LOGIN_ADMIN, SENHA_PADRAO));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEmSegundos").isNumber());
    }

    @Test
    void deveRetornar401ComErroRespostaQuandoSenhaForInvalida() throws Exception {
        String corpo = objectMapper.writeValueAsString(new LoginEntrada(LOGIN_ADMIN, "senha-errada"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.caminho").value("/api/auth/login"))
                .andExpect(jsonPath("$.mensagem").isNotEmpty());
    }

    @Test
    void deveRetornar401AoAcessarRotaProtegidaSemToken() throws Exception {
        mockMvc.perform(get("/api/cavernas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.caminho").value("/api/cavernas"))
                .andExpect(jsonPath("$.mensagem").isNotEmpty());
    }

    @Test
    void devePermitirLeituraParaPerfilConsultaEBloquearEscritaCom403() throws Exception {
        String tokenConsulta = autenticar(LOGIN_CONSULTA);

        mockMvc.perform(get("/api/cavernas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenConsulta))
                .andExpect(status().isOk());

        String payloadCaverna = objectMapper.writeValueAsString(novaCavernaEntrada("SEC-IT-403"));

        mockMvc.perform(post("/api/cavernas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenConsulta)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadCaverna))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.caminho").value("/api/cavernas"))
                .andExpect(jsonPath("$.mensagem").isNotEmpty());
    }

    @Test
    void devePermitirCriarERemoverCavernaParaPesquisadorEBloquearRemocaoParaConsulta() throws Exception {
        String tokenPesquisador = autenticar(LOGIN_PESQUISADOR);
        String tokenConsulta = autenticar(LOGIN_CONSULTA);

        String payloadCaverna = objectMapper.writeValueAsString(novaCavernaEntrada("SEC-IT-DEL"));

        MvcResult criacao = mockMvc.perform(post("/api/cavernas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenPesquisador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadCaverna))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode jsonCriado = objectMapper.readTree(criacao.getResponse().getContentAsString());
        long cavernaId = jsonCriado.get("id").asLong();

        mockMvc.perform(delete("/api/cavernas/{id}", cavernaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenConsulta))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.caminho").value("/api/cavernas/" + cavernaId));

        mockMvc.perform(delete("/api/cavernas/{id}", cavernaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenPesquisador))
                .andExpect(status().isNoContent());
    }

    private String autenticar(String login) throws Exception {
        String corpo = objectMapper.writeValueAsString(new LoginEntrada(login, SENHA_PADRAO));
        MvcResult resultado = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(resultado.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private static CavernaEntrada novaCavernaEntrada(String codigo) {
        return new CavernaEntrada(
                "Gruta Teste Segurança " + codigo,
                codigo,
                "João Pessoa",
                UnidadeFederativa.PB,
                new LocalizacaoDados(
                        new BigDecimal("-7.115320"),
                        new BigDecimal("-34.861050"),
                        DatumGeodesico.SIRGAS_2000),
                new BigDecimal("45.00"),
                new BigDecimal("120.50"));
    }
}