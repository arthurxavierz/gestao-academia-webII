package com.academia.gestao.service;

import java.util.List;

import com.academia.gestao.model.Cobranca;

public interface CobrancaService {

    List<Cobranca> buscarCobrancas(String busca);

}
