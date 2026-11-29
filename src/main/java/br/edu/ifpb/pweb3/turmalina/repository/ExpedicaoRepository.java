package br.edu.ifpb.pweb3.turmalina.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import br.edu.ifpb.pweb3.turmalina.dominio.Expedicao;

public interface ExpedicaoRepository extends JpaRepository<Expedicao, Long>, JpaSpecificationExecutor<Expedicao> {
}