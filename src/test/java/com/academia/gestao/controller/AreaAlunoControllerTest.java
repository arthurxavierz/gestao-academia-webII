package com.academia.gestao.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.time.LocalDate;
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
import com.academia.gestao.model.Cobranca;
import com.academia.gestao.model.Instrutor;
import com.academia.gestao.model.Matricula;
import com.academia.gestao.model.Plano;
import com.academia.gestao.model.StatusCobranca;
import com.academia.gestao.service.AreaAlunoService;

@WebMvcTest(AreaAlunoController.class)
@Import({ TestConfig.class, SecurityConfig.class, AppConfig.class })
public class AreaAlunoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AreaAlunoService areaAlunoService;

    @AfterEach
    void resetMocks() {
        reset(areaAlunoService);
    }

    private Aluno testCreateAluno() {
        Aluno aluno = new Aluno();
        aluno.setId(1L);
        aluno.setNome("João Pereira");
        aluno.setEmail("joao@email.com");
        return aluno;
    }

    private Matricula testCreateMatricula() {
        Plano plano = new Plano();
        plano.setId(1L);
        plano.setNome("Mensal");

        Instrutor instrutor = new Instrutor();
        instrutor.setId(1L);
        instrutor.setNome("Carlos Souza");

        Matricula matricula = new Matricula();
        matricula.setId(1L);
        matricula.setAluno(testCreateAluno());
        matricula.setPlano(plano);
        matricula.setInstrutor(instrutor);
        matricula.setDataInicio(LocalDate.of(2026, 12, 1));
        matricula.setDataFim(LocalDate.of(2026, 12, 31));
        return matricula;
    }

    private Cobranca testCreateCobranca() {
        Cobranca cobranca = new Cobranca();
        cobranca.setId(1L);
        cobranca.setMatricula(testCreateMatricula());
        cobranca.setParcela(1);
        cobranca.setValor(new BigDecimal("99.90"));
        cobranca.setDataVencimento(LocalDate.of(2026, 12, 1));
        cobranca.setStatus(StatusCobranca.ABERTA);
        return cobranca;
    }

    private Acesso testCreateAcesso() {
        Acesso acesso = new Acesso();
        acesso.setId(1L);
        acesso.setAluno(testCreateAluno());
        acesso.setDataHora(LocalDateTime.of(2026, 12, 2, 7, 15));
        acesso.setAutorizado(true);
        acesso.setMotivo("Entrada liberada");
        return acesso;
    }

    @Test
    @DisplayName("GET /minha-conta - Usuário não logado é mandado para o login")
    void testNotAuthenticatedUser() throws Exception {
        mockMvc.perform(get("/minha-conta"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "joao@email.com", authorities = { "Aluno" })
    @DisplayName("GET /minha-conta - Aluno vê o plano, o vencimento, as mensalidades e as entradas")
    void testMinhaContaAluno() throws Exception {
        when(areaAlunoService.getAlunoByEmail("joao@email.com")).thenReturn(testCreateAluno());
        when(areaAlunoService.getMatriculaAtiva(1L)).thenReturn(testCreateMatricula());
        when(areaAlunoService.getCobrancasDaMatricula(1L)).thenReturn(List.of(testCreateCobranca()));
        when(areaAlunoService.getUltimosAcessos(1L)).thenReturn(List.of(testCreateAcesso()));

        mockMvc.perform(get("/minha-conta"))
                .andExpect(status().isOk())
                .andExpect(view().name("aluno/minha-conta"))
                .andExpect(model().attributeExists("aluno", "matricula", "cobrancas", "acessos"))
                .andExpect(content().string(containsString("Olá, João Pereira")))
                .andExpect(content().string(containsString("31/12/2026")))
                .andExpect(content().string(containsString("R$ 99,90")))
                .andExpect(content().string(containsString("02/12/2026 07:15")));
    }

    @Test
    @WithMockUser(username = "joao@email.com", authorities = { "Aluno" })
    @DisplayName("GET /minha-conta - Os dados são buscados pelo e-mail do usuário logado")
    void testMinhaContaBuscaPeloEmailLogado() throws Exception {
        mockMvc.perform(get("/minha-conta").param("email", "outro@email.com"))
                .andExpect(status().isOk());

        verify(areaAlunoService).getAlunoByEmail("joao@email.com");
    }

    @Test
    @WithMockUser(username = "novo@email.com", authorities = { "Aluno" })
    @DisplayName("GET /minha-conta - Usuário sem cadastro de aluno vê o aviso")
    void testMinhaContaSemCadastro() throws Exception {
        mockMvc.perform(get("/minha-conta"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("não está ligado a um cadastro de aluno")))
                .andExpect(content().string(not(containsString("Minhas mensalidades"))));
    }

    @Test
    @WithMockUser(username = "recepcao@academia.com", authorities = { "Recepcao" })
    @DisplayName("GET /minha-conta - Recepção não acessa a área do aluno")
    void testMinhaContaRecepcao() throws Exception {
        mockMvc.perform(get("/minha-conta"))
                .andExpect(status().isForbidden());
    }

}
