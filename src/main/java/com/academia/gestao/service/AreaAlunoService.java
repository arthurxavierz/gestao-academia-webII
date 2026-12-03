package com.academia.gestao.service;

import java.util.List;

import com.academia.gestao.model.Acesso;
import com.academia.gestao.model.Aluno;
import com.academia.gestao.model.Cobranca;
import com.academia.gestao.model.Matricula;

public interface AreaAlunoService {

    Aluno getAlunoByEmail(String email);

    Matricula getMatriculaAtiva(Long alunoId);

    List<Cobranca> getCobrancasDaMatricula(Long matriculaId);

    List<Acesso> getUltimosAcessos(Long alunoId);

}
