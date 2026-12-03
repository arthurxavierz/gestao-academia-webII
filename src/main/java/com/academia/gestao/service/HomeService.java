package com.academia.gestao.service;

import java.math.BigDecimal;
import java.util.Map;

public interface HomeService {

    long getAlunosAtivos();

    BigDecimal getReceitaDoMes();

    long getMensalidadesAtrasadas();

    Map<String, Long> getEntradasDaSemana();

}
