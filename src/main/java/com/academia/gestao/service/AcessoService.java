package com.academia.gestao.service;

import java.util.List;

import com.academia.gestao.model.Acesso;
import com.academia.gestao.model.Aluno;

public interface AcessoService {

    List<Acesso> getAllAcessos();

    List<Aluno> getAllAlunos();

    Acesso registrarEntrada(Long alunoId) throws IllegalStateException;

}
