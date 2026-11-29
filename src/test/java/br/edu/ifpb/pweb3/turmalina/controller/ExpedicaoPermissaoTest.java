package br.edu.ifpb.pweb3.turmalina.controller;

import br.edu.ifpb.pweb3.turmalina.service.ExpedicaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExpedicaoController.class)
@AutoConfigureMockMvc(addFilters = false)
class ExpedicaoPermissaoTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ExpedicaoService servico;

    @Test
    @WithMockUser(roles = "CONSULTA")
    void recusaRemocaoComPerfilConsulta() throws Exception {
        mvc.perform(delete("/api/expedicoes/7"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.caminho").value("/api/expedicoes/7"));

        verifyNoInteractions(servico);
    }

    @Test
    @WithMockUser(roles = "PESQUISADOR")
    void removeComPerfilPesquisador() throws Exception {
        mvc.perform(delete("/api/expedicoes/7")).andExpect(status().isNoContent());

        verify(servico).remover(7L);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void removeComPerfilAdministrador() throws Exception {
        mvc.perform(delete("/api/expedicoes/7")).andExpect(status().isNoContent());

        verify(servico).remover(7L);
    }

    @Test
    @WithMockUser(roles = "CONSULTA")
    void consultaComPerfilConsulta() throws Exception {
        mvc.perform(get("/api/expedicoes/7")).andExpect(status().isOk());

        verify(servico).buscar(7L);
    }

    @TestConfiguration
    @EnableMethodSecurity
    static class SegurancaPorMetodo {
    }
}
