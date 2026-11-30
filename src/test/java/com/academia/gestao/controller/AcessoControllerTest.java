package com.academia.gestao.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDateTime;
import java.util.List;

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
import com.academia.gestao.model.Acesso;
import com.academia.gestao.model.Aluno;
import com.academia.gestao.service.AcessoService;

@WebMvcTest(AcessoController.class)
@Import({ TestConfig.class, SecurityConfig.class, AppConfig.class })
public class AcessoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AcessoService acessoService;

    @AfterEach
    void resetMocks() {
        reset(acessoService);
    }

    private Aluno testCreateAluno() {
        Aluno aluno = new Aluno();
        aluno.setId(1L);
        aluno.setNome("João Pereira");
        aluno.setCpf("12345678901");
        return aluno;
    }

    private Acesso testCreateAcesso(boolean autorizado, String motivo) {
        Acesso acesso = new Acesso();
        acesso.setId(1L);
        acesso.setAluno(testCreateAluno());
        acesso.setDataHora(LocalDateTime.of(2026, 11, 29, 7, 30));
        acesso.setAutorizado(autorizado);
        acesso.setMotivo(motivo);
        return acesso;
    }

    @Test
    @DisplayName("GET /acessos - Usuário não logado é mandado para o login")
    void testIndexNotAuthenticatedUser() throws Exception {
        mockMvc.perform(get("/acessos"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "recepcao@academia.com", authorities = { "Recepcao" })
    @DisplayName("GET /acessos - Recepção vê o histórico de entradas e os alunos")
    void testIndexRecepcao() throws Exception {
        when(acessoService.getAllAcessos()).thenReturn(List.of(testCreateAcesso(false, "Mensalidade atrasada")));
        when(acessoService.getAllAlunos()).thenReturn(List.of(testCreateAluno()));

        mockMvc.perform(get("/acessos"))
                .andExpect(status().isOk())
                .andExpect(view().name("acesso/index"))
                .andExpect(model().attributeExists("acessos", "alunos"))
                .andExpect(content().string(containsString("29/11/2026 07:30")))
                .andExpect(content().string(containsString("Negada")))
                .andExpect(content().string(containsString("Mensalidade atrasada")));
    }

    @Test
    @WithMockUser(username = "aluno@academia.com", authorities = { "Aluno" })
    @DisplayName("GET /acessos - Aluno não pode ver o check-in")
    void testIndexAluno() throws Exception {
        mockMvc.perform(get("/acessos"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "recepcao@academia.com", authorities = { "Recepcao" })
    @DisplayName("POST /acessos/registrar - Aluno em dia tem a entrada liberada")
    void testRegistrarLiberado() throws Exception {
        when(acessoService.registrarEntrada(1L)).thenReturn(testCreateAcesso(true, "Entrada liberada"));

        mockMvc.perform(post("/acessos/registrar").with(csrf()).param("alunoId", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(view().name("redirect:/acessos?liberado"));

        verify(acessoService).registrarEntrada(1L);
    }

    @Test
    @WithMockUser(username = "recepcao@academia.com", authorities = { "Recepcao" })
    @DisplayName("POST /acessos/registrar - Aluno sem matrícula ativa tem a entrada negada")
    void testRegistrarNegado() throws Exception {
        when(acessoService.registrarEntrada(1L)).thenReturn(testCreateAcesso(false, "Sem matrícula ativa"));

        mockMvc.perform(post("/acessos/registrar").with(csrf()).param("alunoId", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(view().name("redirect:/acessos?negado"));
    }

    @Test
    @WithMockUser(username = "recepcao@academia.com", authorities = { "Recepcao" })
    @DisplayName("POST /acessos/registrar - Sem escolher o aluno volta com aviso")
    void testRegistrarSemAluno() throws Exception {
        when(acessoService.registrarEntrada(null)).thenThrow(new IllegalStateException("Escolha um aluno."));

        mockMvc.perform(post("/acessos/registrar").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(view().name("redirect:/acessos?erroAluno"));
    }

    @Test
    @WithMockUser(username = "aluno@academia.com", authorities = { "Aluno" })
    @DisplayName("POST /acessos/registrar - Aluno não pode registrar entrada")
    void testRegistrarAluno() throws Exception {
        mockMvc.perform(post("/acessos/registrar").with(csrf()).param("alunoId", "1"))
                .andExpect(status().isForbidden());

        verify(acessoService, never()).registrarEntrada(any());
    }

}
