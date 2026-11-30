package com.academia.gestao.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.academia.gestao.model.Acesso;
import com.academia.gestao.service.AcessoService;

@Controller
public class AcessoController {

    @Autowired
    private AcessoService acessoService;

    @GetMapping("/acessos")
    public String index(Model model) {
        model.addAttribute("acessos", acessoService.getAllAcessos());
        model.addAttribute("alunos", acessoService.getAllAlunos());
        return "acesso/index";
    }

    @PostMapping("/acessos/registrar")
    public String registrar(@RequestParam(required = false) Long alunoId) {
        try {
            Acesso acesso = acessoService.registrarEntrada(alunoId);
            return acesso.isAutorizado() ? "redirect:/acessos?liberado" : "redirect:/acessos?negado";
        } catch (IllegalStateException e) {
            return "redirect:/acessos?erroAluno";
        }
    }

}
