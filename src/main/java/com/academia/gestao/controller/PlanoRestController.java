package com.academia.gestao.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.academia.gestao.model.Modalidade;
import com.academia.gestao.model.Plano;
import com.academia.gestao.service.PlanoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/planos")
public class PlanoRestController {

    private final PlanoService planoService;

    public PlanoRestController(PlanoService planoService) {
        this.planoService = planoService;
    }

    @GetMapping
    public ResponseEntity<List<Plano>> getAllPlanos() {
        return ResponseEntity.ok(planoService.getAllPlanos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Plano> getPlanoById(@PathVariable Long id) {
        Plano plano = planoService.getPlanoById(id);
        if (plano == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(plano);
    }

    @PostMapping
    public ResponseEntity<?> createPlano(@Valid @RequestBody Plano plano, BindingResult result) {
        if (result.hasErrors()) {
            return ResponseEntity.badRequest().body(result.getAllErrors());
        }

        Plano planoSalvo = planoService.savePlano(plano, modalidadeIds(plano));

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(planoSalvo.getId())
                .toUri();

        return ResponseEntity.created(location).body(planoSalvo);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updatePlano(@PathVariable Long id, @Valid @RequestBody Plano plano, BindingResult result) {
        if (result.hasErrors()) {
            return ResponseEntity.badRequest().body(result.getAllErrors());
        }
        try {
            return ResponseEntity.ok(planoService.updatePlano(id, plano, modalidadeIds(plano)));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePlano(@PathVariable Long id) {
        if (planoService.getPlanoById(id) == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            planoService.deletePlano(id);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        return ResponseEntity.noContent().build();
    }

    private List<Long> modalidadeIds(Plano plano) {
        return plano.getModalidades().stream().map(Modalidade::getId).toList();
    }

}
