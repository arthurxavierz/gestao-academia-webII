package com.academia.gestao.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.academia.gestao.model.Acesso;
import com.academia.gestao.model.Cobranca;
import com.academia.gestao.model.Pagamento;
import com.academia.gestao.model.StatusCobranca;
import com.academia.gestao.model.StatusMatricula;
import com.academia.gestao.repository.AcessoRepository;
import com.academia.gestao.repository.CobrancaRepository;
import com.academia.gestao.repository.MatriculaRepository;
import com.academia.gestao.repository.PagamentoRepository;

@Service
public class HomeServiceImpl implements HomeService {

    private final MatriculaRepository matriculaRepository;
    private final PagamentoRepository pagamentoRepository;
    private final CobrancaRepository cobrancaRepository;
    private final AcessoRepository acessoRepository;

    public HomeServiceImpl(MatriculaRepository matriculaRepository, PagamentoRepository pagamentoRepository,
            CobrancaRepository cobrancaRepository, AcessoRepository acessoRepository) {
        this.matriculaRepository = matriculaRepository;
        this.pagamentoRepository = pagamentoRepository;
        this.cobrancaRepository = cobrancaRepository;
        this.acessoRepository = acessoRepository;
    }

    @Override
    public long getAlunosAtivos() {
        return matriculaRepository.countByStatus(StatusMatricula.ATIVA);
    }

    @Override
    public BigDecimal getReceitaDoMes() {
        LocalDate hoje = LocalDate.now();
        List<Pagamento> pagamentos = pagamentoRepository.findByDataPagamentoBetween(hoje.withDayOfMonth(1),
                hoje.withDayOfMonth(hoje.lengthOfMonth()));

        BigDecimal total = BigDecimal.ZERO;
        for (Pagamento pagamento : pagamentos) {
            total = total.add(pagamento.getValorPago());
        }
        return total;
    }

    @Override
    public long getMensalidadesAtrasadas() {
        List<Cobranca> vencidas = cobrancaRepository.findByStatusAndDataVencimentoBefore(StatusCobranca.ABERTA,
                LocalDate.now());
        for (Cobranca cobranca : vencidas) {
            cobranca.setStatus(StatusCobranca.ATRASADA);
        }
        cobrancaRepository.saveAll(vencidas);

        return cobrancaRepository.countByStatus(StatusCobranca.ATRASADA);
    }

    @Override
    public Map<String, Long> getEntradasDaSemana() {
        DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM");
        LocalDate inicio = LocalDate.now().minusDays(6);

        Map<String, Long> entradas = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            entradas.put(inicio.plusDays(i).format(formato), 0L);
        }

        List<Acesso> acessos = acessoRepository.findByDataHoraAfter(inicio.atStartOfDay());
        for (Acesso acesso : acessos) {
            if (acesso.isAutorizado()) {
                String dia = acesso.getDataHora().format(formato);
                entradas.put(dia, entradas.getOrDefault(dia, 0L) + 1);
            }
        }
        return entradas;
    }

}
