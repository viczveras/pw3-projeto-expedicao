package br.edu.ifpb.pweb3.turmalina.repository;

import br.edu.ifpb.pweb3.turmalina.dominio.PlanoSeguranca;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PlanoSegurancaRepository extends JpaRepository<PlanoSeguranca, Long> {

    Optional<PlanoSeguranca> findByExpedicaoId(Long expedicaoId);
}
