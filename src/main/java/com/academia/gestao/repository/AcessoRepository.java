package com.academia.gestao.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.academia.gestao.model.Acesso;

@Repository
public interface AcessoRepository extends JpaRepository<Acesso, Long> {

    List<Acesso> findAllByOrderByDataHoraDesc();

    List<Acesso> findTop10ByAlunoIdOrderByDataHoraDesc(Long alunoId);

    List<Acesso> findByDataHoraAfter(LocalDateTime dataHora);

}
