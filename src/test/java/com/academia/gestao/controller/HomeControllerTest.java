package com.academia.gestao.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.academia.gestao.config.AppConfig;
import com.academia.gestao.config.SecurityConfig;
import com.academia.gestao.config.TestConfig;
import com.academia.gestao.service.HomeService;

@WebMvcTest(HomeController.class)
@Import({ TestConfig.class, SecurityConfig.class, AppConfig.class })
public class HomeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private HomeService homeService;

    @AfterEach
    void resetMocks() {
        reset(homeService);
    }

    private Map<String, Long> testCreateEntradas() {
        Map<String, Long> entradas = new LinkedHashMap<>();
        entradas.put("01/12", 4L);
        entradas.put("02/12", 8L);
        return entradas;
    }

    @Test
    @DisplayName("GET / - Usuário não logado é mandado para o login")
    void testNotAuthenticatedUser() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(authorities = { "Admin" })
    @DisplayName("GET / - Admin vê o painel com os indicadores e as entradas da semana")
    void testPainelAdmin() throws Exception {
        when(homeService.getAlunosAtivos()).thenReturn(12L);
        when(homeService.getReceitaDoMes()).thenReturn(new BigDecimal("1549.50"));
        when(homeService.getMensalidadesAtrasadas()).thenReturn(3L);
        when(homeService.getEntradasDaSemana()).thenReturn(testCreateEntradas());

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(model().attribute("alunosAtivos", 12L))
                .andExpect(model().attribute("atrasadas", 3L))
                .andExpect(model().attribute("maiorEntrada", 8L))
                .andExpect(content().string(containsString("R$ 1.549,50")))
                .andExpect(content().string(containsString("Entradas da semana")))
                .andExpect(content().string(containsString("height: 75%")));
    }

    @Test
    @WithMockUser(authorities = { "Recepcao" })
    @DisplayName("GET / - Recepção não vê a receita, mas vê os atalhos do atendimento")
    void testPainelRecepcao() throws Exception {
        when(homeService.getReceitaDoMes()).thenReturn(BigDecimal.ZERO);

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Receita do mês"))))
                .andExpect(content().string(containsString("Cadastro e busca de alunos")));
    }

    @Test
    @WithMockUser(authorities = { "Aluno" })
    @DisplayName("GET / - Aluno vê o atalho da sua conta e não vê os atalhos do atendimento")
    void testPainelAluno() throws Exception {
        when(homeService.getReceitaDoMes()).thenReturn(BigDecimal.ZERO);

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Receita do mês"))))
                .andExpect(content().string(not(containsString("Cadastro e busca de alunos"))))
                .andExpect(content().string(containsString("Plano, mensalidades e entradas")));
    }

}
