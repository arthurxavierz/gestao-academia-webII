package com.academia.gestao.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.academia.gestao.service.CobrancaService;

@Controller
public class CobrancaController {

    @Autowired
    private CobrancaService cobrancaService;

    @GetMapping("/mensalidades")
    public String index(@RequestParam(required = false) String busca, Model model) {
        model.addAttribute("cobrancas", cobrancaService.buscarCobrancas(busca));
        model.addAttribute("busca", busca);
        return "cobranca/index";
    }

}
