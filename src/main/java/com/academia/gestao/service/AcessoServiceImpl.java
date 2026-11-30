package com.academia.gestao.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.academia.gestao.model.Acesso;
import com.academia.gestao.model.Aluno;
import com.academia.gestao.model.StatusCobranca;
import com.academia.gestao.model.StatusMatricula;
import com.academia.gestao.repository.AcessoRepository;
import com.academia.gestao.repository.AlunoRepository;
import com.academia.gestao.repository.CobrancaRepository;
import com.academia.gestao.repository.MatriculaRepository;

@Service
public class AcessoServiceImpl implements AcessoService {

    private final AcessoRepository acessoRepository;
    private final AlunoRepository alunoRepository;
    private final MatriculaRepository matriculaRepository;
    private final CobrancaRepository cobrancaRepository;

    public AcessoServiceImpl(AcessoRepository acessoRepository, AlunoRepository alunoRepository,
            MatriculaRepository matriculaRepository, CobrancaRepository cobrancaRepository) {
        this.acessoRepository = acessoRepository;
        this.alunoRepository = alunoRepository;
        this.matriculaRepository = matriculaRepository;
        this.cobrancaRepository = cobrancaRepository;
    }

    @Override
    public List<Acesso> getAllAcessos() {
        return acessoRepository.findAllByOrderByDataHoraDesc();
    }

    @Override
    public List<Aluno> getAllAlunos() {
        return alunoRepository.findAll();
    }

    @Override
    public Acesso registrarEntrada(Long alunoId) throws IllegalStateException {
        if (alunoId == null) {
            throw new IllegalStateException("Escolha um aluno.");
        }

        Aluno aluno = alunoRepository.findById(alunoId)
                .orElseThrow(() -> new IllegalStateException("Aluno não encontrado."));

        Acesso acesso = new Acesso();
        acesso.setAluno(aluno);
        acesso.setDataHora(LocalDateTime.now());

        if (!matriculaRepository.existsByAlunoIdAndStatus(aluno.getId(), StatusMatricula.ATIVA)) {
            acesso.setAutorizado(false);
            acesso.setMotivo("Sem matrícula ativa");
        } else if (cobrancaRepository.existsByMatriculaAlunoIdAndMatriculaStatusAndStatusNotAndDataVencimentoBefore(
                aluno.getId(), StatusMatricula.ATIVA, StatusCobranca.PAGA, LocalDate.now())) {
            acesso.setAutorizado(false);
            acesso.setMotivo("Mensalidade atrasada");
        } else {
            acesso.setAutorizado(true);
            acesso.setMotivo("Entrada liberada");
        }

        return acessoRepository.save(acesso);
    }

}
