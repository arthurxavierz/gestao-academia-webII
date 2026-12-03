package com.academia.gestao.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import com.academia.gestao.model.Acesso;
import com.academia.gestao.model.Aluno;
import com.academia.gestao.model.Cobranca;
import com.academia.gestao.model.Matricula;
import com.academia.gestao.model.StatusCobranca;
import com.academia.gestao.model.StatusMatricula;
import com.academia.gestao.repository.AcessoRepository;
import com.academia.gestao.repository.AlunoRepository;
import com.academia.gestao.repository.CobrancaRepository;
import com.academia.gestao.repository.MatriculaRepository;

@Service
public class AreaAlunoServiceImpl implements AreaAlunoService {

    private final AlunoRepository alunoRepository;
    private final MatriculaRepository matriculaRepository;
    private final CobrancaRepository cobrancaRepository;
    private final AcessoRepository acessoRepository;

    public AreaAlunoServiceImpl(AlunoRepository alunoRepository, MatriculaRepository matriculaRepository,
            CobrancaRepository cobrancaRepository, AcessoRepository acessoRepository) {
        this.alunoRepository = alunoRepository;
        this.matriculaRepository = matriculaRepository;
        this.cobrancaRepository = cobrancaRepository;
        this.acessoRepository = acessoRepository;
    }

    @Override
    public Aluno getAlunoByEmail(String email) {
        return alunoRepository.findFirstByEmail(email).orElse(null);
    }

    @Override
    public Matricula getMatriculaAtiva(Long alunoId) {
        return matriculaRepository.findFirstByAlunoIdAndStatus(alunoId, StatusMatricula.ATIVA).orElse(null);
    }

    @Override
    public List<Cobranca> getCobrancasDaMatricula(Long matriculaId) {
        List<Cobranca> cobrancas = cobrancaRepository.findByMatriculaIdOrderByDataVencimentoAsc(matriculaId);

        for (Cobranca cobranca : cobrancas) {
            if (cobranca.getStatus() == StatusCobranca.ABERTA && cobranca.getDataVencimento().isBefore(LocalDate.now())) {
                cobranca.setStatus(StatusCobranca.ATRASADA);
                cobrancaRepository.save(cobranca);
            }
        }
        return cobrancas;
    }

    @Override
    public List<Acesso> getUltimosAcessos(Long alunoId) {
        return acessoRepository.findTop10ByAlunoIdOrderByDataHoraDesc(alunoId);
    }

}
