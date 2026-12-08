package com.academia.gestao.plano;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.academia.gestao.model.Plano;
import com.academia.gestao.model.User;
import com.academia.gestao.repository.PlanoRepository;
import com.academia.gestao.service.UserService;

import jakarta.transaction.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class PlanoRestIntegrationTest {

    private static final String SENHA = "teste123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PlanoRepository planoRepository;

    @Autowired
    private UserService userService;

    @BeforeEach
    void criarUsuarios() {
        criarUsuario("Admin Teste", "admin@teste.com", "Admin");
        criarUsuario("Recepcao Teste", "recepcao@teste.com", "Recepcao");
    }

    private void criarUsuario(String nome, String email, String perfil) {
        User user = new User();
        user.setName(nome);
        user.setEmail(email);
        user.setPassword(SENHA);
        user.setRoles(List.of(perfil));
        userService.saveUser(user);
    }

    private Plano criarPlano(String nome) {
        Plano plano = new Plano();
        plano.setNome(nome);
        plano.setValor(new BigDecimal("99.90"));
        plano.setDuracaoDias(30);
        return planoRepository.save(plano);
    }

    @Test
    @DisplayName("GET /api/planos sem login - 401 Unauthorized")
    void testSemAutenticacao() throws Exception {
        mockMvc.perform(get("/api/planos"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /api/planos - Admin cadastra um plano e ele fica salvo no banco")
    void testPostCadastraNoBanco() throws Exception {
        String json = """
                {"nome": "Semestral", "valor": 499.90, "duracaoDias": 180}
                """;

        mockMvc.perform(post("/api/planos")
                .with(httpBasic("admin@teste.com", SENHA))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.nome").value("Semestral"));

        assertTrue(planoRepository.findAll()
                .stream()
                .anyMatch(p -> "Semestral".equals(p.getNome()) && p.getDuracaoDias() == 180));
    }

    @Test
    @DisplayName("GET, PUT e DELETE /api/planos/{id} - Admin consulta, altera e exclui no banco")
    void testConsultaAlteraExclui() throws Exception {
        Plano plano = criarPlano("Mensal");

        mockMvc.perform(get("/api/planos/" + plano.getId()).with(httpBasic("admin@teste.com", SENHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Mensal"));

        String json = """
                {"nome": "Mensal Plus", "valor": 129.90, "duracaoDias": 30, "ativo": true}
                """;
        mockMvc.perform(put("/api/planos/" + plano.getId())
                .with(httpBasic("admin@teste.com", SENHA))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk());

        Plano alterado = planoRepository.findById(plano.getId()).orElseThrow();
        assertEquals("Mensal Plus", alterado.getNome());
        assertEquals(new BigDecimal("129.90"), alterado.getValor());

        mockMvc.perform(delete("/api/planos/" + plano.getId()).with(httpBasic("admin@teste.com", SENHA)))
                .andExpect(status().isNoContent());
        assertFalse(planoRepository.existsById(plano.getId()));

        mockMvc.perform(get("/api/planos/" + plano.getId()).with(httpBasic("admin@teste.com", SENHA)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/planos - plano inválido volta 400 e não salva")
    void testPostInvalido() throws Exception {
        long antes = planoRepository.count();

        mockMvc.perform(post("/api/planos")
                .with(httpBasic("admin@teste.com", SENHA))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\": \"\", \"valor\": 0}"))
                .andExpect(status().isBadRequest());

        assertEquals(antes, planoRepository.count());
    }

    @Test
    @DisplayName("Recepção consulta a API, mas não cadastra (403)")
    void testRecepcaoNaoCadastra() throws Exception {
        long antes = planoRepository.count();

        mockMvc.perform(get("/api/planos").with(httpBasic("recepcao@teste.com", SENHA)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/planos")
                .with(httpBasic("recepcao@teste.com", SENHA))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\": \"Anual\", \"valor\": 899.90, \"duracaoDias\": 365}"))
                .andExpect(status().isForbidden());

        assertEquals(antes, planoRepository.count());
    }

}
