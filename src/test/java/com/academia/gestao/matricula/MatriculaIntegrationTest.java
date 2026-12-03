package com.academia.gestao.matricula;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.academia.gestao.model.Aluno;
import com.academia.gestao.model.Cobranca;
import com.academia.gestao.model.Instrutor;
import com.academia.gestao.model.Matricula;
import com.academia.gestao.model.Plano;
import com.academia.gestao.model.StatusCobranca;
import com.academia.gestao.model.StatusMatricula;
import com.academia.gestao.repository.AcessoRepository;
import com.academia.gestao.repository.AlunoRepository;
import com.academia.gestao.repository.CobrancaRepository;
import com.academia.gestao.repository.InstrutorRepository;
import com.academia.gestao.repository.MatriculaRepository;
import com.academia.gestao.repository.PlanoRepository;

import jakarta.transaction.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class MatriculaIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PlanoRepository planoRepository;

    @Autowired
    private InstrutorRepository instrutorRepository;

    @Autowired
    private AlunoRepository alunoRepository;

    @Autowired
    private MatriculaRepository matriculaRepository;

    @Autowired
    private CobrancaRepository cobrancaRepository;

    @Autowired
    private AcessoRepository acessoRepository;

    private Plano criarPlano() {
        Plano plano = new Plano();
        plano.setNome("Trimestral");
        plano.setValor(new BigDecimal("269.70"));
        plano.setDuracaoDias(90);
        return planoRepository.save(plano);
    }

    private Instrutor criarInstrutor() {
        Instrutor instrutor = new Instrutor();
        instrutor.setNome("Carlos Souza");
        instrutor.setCref("012345-G/MG");
        return instrutorRepository.save(instrutor);
    }

    private Aluno cadastrarAluno(String cpf, String email) throws Exception {
        mockMvc.perform(post("/alunos/salvar")
                .with(user("recepcao@academia.com").authorities(new SimpleGrantedAuthority("Recepcao")))
                .with(csrf())
                .param("nome", "Ana Lima")
                .param("cpf", cpf)
                .param("email", email)
                .param("telefone", "(34) 99999-0000")
                .param("dataNascimento", "2000-05-10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/alunos"));

        return alunoRepository.findFirstByEmail(email).get();
    }

    private void matricular(Aluno aluno, Plano plano, Instrutor instrutor, LocalDate inicio) throws Exception {
        mockMvc.perform(post("/matriculas/salvar")
                .with(user("recepcao@academia.com").authorities(new SimpleGrantedAuthority("Recepcao")))
                .with(csrf())
                .param("aluno.id", aluno.getId().toString())
                .param("plano.id", plano.getId().toString())
                .param("instrutor.id", instrutor.getId().toString())
                .param("dataInicio", inicio.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/matriculas"));
    }

    @Test
    void testLoginDoAdmin() throws Exception {
        mockMvc.perform(formLogin("/login").user("admin@academia.com").password("teste123"))
                .andExpect(authenticated().withAuthorities(List.of(new SimpleGrantedAuthority("Admin"))));

        mockMvc.perform(formLogin("/login").user("admin@academia.com").password("errada"))
                .andExpect(unauthenticated());
    }

    @Test
    void testFluxoCompletoDoAluno() throws Exception {
        Plano plano = criarPlano();
        Instrutor instrutor = criarInstrutor();
        Aluno aluno = cadastrarAluno("111.222.333-44", "ana@email.com");

        // Matrícula gera as mensalidades do plano
        matricular(aluno, plano, instrutor, LocalDate.now());
        Matricula matricula = matriculaRepository.findFirstByAlunoIdAndStatus(aluno.getId(), StatusMatricula.ATIVA).get();
        assertEquals(LocalDate.now().plusDays(90), matricula.getDataFim());

        List<Cobranca> cobrancas = cobrancaRepository.findByMatriculaIdOrderByDataVencimentoAsc(matricula.getId());
        assertEquals(3, cobrancas.size());
        assertEquals(new BigDecimal("89.90"), cobrancas.get(0).getValor());

        // Recepção registra o pagamento da primeira parcela
        mockMvc.perform(post("/pagamentos/salvar")
                .with(user("recepcao@academia.com").authorities(new SimpleGrantedAuthority("Recepcao")))
                .with(csrf())
                .param("cobranca.id", cobrancas.get(0).getId().toString())
                .param("formaPagamento", "Pix"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mensalidades?pago"));
        assertEquals(StatusCobranca.PAGA, cobrancaRepository.findById(cobrancas.get(0).getId()).get().getStatus());

        // Check-in liberado
        mockMvc.perform(post("/acessos/registrar")
                .with(user("recepcao@academia.com").authorities(new SimpleGrantedAuthority("Recepcao")))
                .with(csrf())
                .param("alunoId", aluno.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acessos?liberado"));
        assertEquals(1, acessoRepository.findTop10ByAlunoIdOrderByDataHoraDesc(aluno.getId()).size());

        // O aluno vê tudo na área dele
        mockMvc.perform(get("/minha-conta").with(user("ana@email.com").authorities(new SimpleGrantedAuthority("Aluno"))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Olá, Ana Lima")))
                .andExpect(content().string(containsString("Trimestral")))
                .andExpect(content().string(containsString("Paga")))
                .andExpect(content().string(containsString("Entrada liberada")));
    }

    @Test
    void testCheckinNegadoComMensalidadeAtrasada() throws Exception {
        Plano plano = criarPlano();
        Instrutor instrutor = criarInstrutor();
        Aluno aluno = cadastrarAluno("555.666.777-88", "bia@email.com");
        matricular(aluno, plano, instrutor, LocalDate.now().minusMonths(2));

        mockMvc.perform(post("/acessos/registrar")
                .with(user("recepcao@academia.com").authorities(new SimpleGrantedAuthority("Recepcao")))
                .with(csrf())
                .param("alunoId", aluno.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acessos?negado"));

        assertEquals("Mensalidade atrasada",
                acessoRepository.findTop10ByAlunoIdOrderByDataHoraDesc(aluno.getId()).get(0).getMotivo());
    }

    @Test
    void testNaoMatriculaDuasVezes() throws Exception {
        Plano plano = criarPlano();
        Instrutor instrutor = criarInstrutor();
        Aluno aluno = cadastrarAluno("999.888.777-66", "caio@email.com");
        matricular(aluno, plano, instrutor, LocalDate.now());

        mockMvc.perform(post("/matriculas/salvar")
                .with(user("recepcao@academia.com").authorities(new SimpleGrantedAuthority("Recepcao")))
                .with(csrf())
                .param("aluno.id", aluno.getId().toString())
                .param("plano.id", plano.getId().toString())
                .param("instrutor.id", instrutor.getId().toString())
                .param("dataInicio", LocalDate.now().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("matricula/form"))
                .andExpect(model().hasErrors());

        assertEquals(1, matriculaRepository.count());
    }

    @Test
    void testPermissoesPorPerfil() throws Exception {
        mockMvc.perform(get("/alunos").with(user("ana@email.com").authorities(new SimpleGrantedAuthority("Aluno"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/planos/novo").with(user("recepcao@academia.com").authorities(new SimpleGrantedAuthority("Recepcao"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/minha-conta").with(user("admin@academia.com").authorities(new SimpleGrantedAuthority("Admin"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/planos/novo").with(user("admin@academia.com").authorities(new SimpleGrantedAuthority("Admin"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/mensalidades"))
                .andExpect(status().is3xxRedirection());
    }

}
