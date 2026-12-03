package com.academia.gestao.controller;

import java.util.Collections;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.academia.gestao.service.HomeService;

@Controller
public class HomeController {

    private final HomeService homeService;

    public HomeController(HomeService homeService) {
        this.homeService = homeService;
    }

    @GetMapping("/")
    public String index(Model model) {
        Map<String, Long> entradas = homeService.getEntradasDaSemana();

        model.addAttribute("alunosAtivos", homeService.getAlunosAtivos());
        model.addAttribute("receitaMes", homeService.getReceitaDoMes());
        model.addAttribute("atrasadas", homeService.getMensalidadesAtrasadas());
        model.addAttribute("entradas", entradas);
        model.addAttribute("maiorEntrada", entradas.isEmpty() ? 0L : Collections.max(entradas.values()));
        return "index";
    }

}
