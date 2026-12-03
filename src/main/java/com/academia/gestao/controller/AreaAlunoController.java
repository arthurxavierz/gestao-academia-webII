package com.academia.gestao.controller;

import java.security.Principal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.academia.gestao.model.Aluno;
import com.academia.gestao.model.Matricula;
import com.academia.gestao.service.AreaAlunoService;

@Controller
public class AreaAlunoController {

    @Autowired
    private AreaAlunoService areaAlunoService;

    @GetMapping("/minha-conta")
    public String minhaConta(Principal principal, Model model) {
        Aluno aluno = areaAlunoService.getAlunoByEmail(principal.getName());
        model.addAttribute("aluno", aluno);

        if (aluno != null) {
            Matricula matricula = areaAlunoService.getMatriculaAtiva(aluno.getId());
            model.addAttribute("matricula", matricula);
            model.addAttribute("acessos", areaAlunoService.getUltimosAcessos(aluno.getId()));

            if (matricula != null) {
                model.addAttribute("cobrancas", areaAlunoService.getCobrancasDaMatricula(matricula.getId()));
            }
        }

        return "aluno/minha-conta";
    }

}
