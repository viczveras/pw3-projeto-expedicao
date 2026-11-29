package br.edu.ifpb.pweb3.turmalina.repository;

import br.edu.ifpb.pweb3.turmalina.consulta.dto.ParticipanteResumo;
import br.edu.ifpb.pweb3.turmalina.dominio.Expedicao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExpedicaoRepository extends JpaRepository<Expedicao, Long> {

    boolean existsByCodigo(String codigo);

    Optional<Expedicao> buscarComCavernaESetores(@Param("expedicaoId") Long expedicaoId);

    @Query(name = "Participacao.listarResumoPorExpedicao")
    List<ParticipanteResumo> listarParticipantes(@Param("expedicaoId") Long expedicaoId);

    @Query("select count(c) > 0 from Coleta c where c.expedicao.id = :expedicaoId")
    boolean possuiColeta(@Param("expedicaoId") Long expedicaoId);

    @Query("select count(m) > 0 from MovimentacaoEquipamento m where m.expedicao.id = :expedicaoId")
    boolean possuiMovimentacao(@Param("expedicaoId") Long expedicaoId);

    @Override
    @EntityGraph(attributePaths = "caverna")
    Page<Expedicao> findAll(Pageable paginacao);
}
