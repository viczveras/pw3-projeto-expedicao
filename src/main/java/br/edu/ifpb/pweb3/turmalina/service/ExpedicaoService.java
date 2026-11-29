package br.edu.ifpb.pweb3.turmalina.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifpb.pweb3.turmalina.consulta.dto.ExpedicaoResumo;
import br.edu.ifpb.pweb3.turmalina.dominio.Expedicao;
import br.edu.ifpb.pweb3.turmalina.dominio.Participacao;
import br.edu.ifpb.pweb3.turmalina.dominio.Pessoa;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoExpedicao;
import br.edu.ifpb.pweb3.turmalina.repository.ExpedicaoRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;

@Service
public class ExpedicaoService {

    private final ExpedicaoRepository repositorio;

    public ExpedicaoService(ExpedicaoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Transactional(readOnly = true)
    public Page<ExpedicaoResumo> listar(SituacaoExpedicao situacao,
                                        LocalDate inicioDe,
                                        LocalDate inicioAte,
                                        Long cavernaId,
                                        BigDecimal orcamentoMinimo,
                                        Long participanteId,
                                        String participanteNome,
                                        Pageable paginacao) {
        Specification<Expedicao> filtro = comFiltros(
                situacao, inicioDe, inicioAte, cavernaId, orcamentoMinimo, participanteId, participanteNome);
        return repositorio.findAll(filtro, paginacao).map(ExpedicaoService::paraResumo);
    }

    private static Specification<Expedicao> comFiltros(SituacaoExpedicao situacao,
                                                       LocalDate inicioDe,
                                                       LocalDate inicioAte,
                                                       Long cavernaId,
                                                       BigDecimal orcamentoMinimo,
                                                       Long participanteId,
                                                       String participanteNome) {
        return (root, query, cb) -> {
            List<Predicate> condicoes = new ArrayList<>();

            if (situacao != null) {
                condicoes.add(cb.equal(root.get("situacao"), situacao));
            }
            if (inicioDe != null) {
                condicoes.add(cb.greaterThanOrEqualTo(root.get("inicioPrevisto"), inicioDe.atStartOfDay()));
            }
            if (inicioAte != null) {
                condicoes.add(cb.lessThan(root.get("inicioPrevisto"), inicioAte.plusDays(1).atStartOfDay()));
            }
            if (cavernaId != null) {
                condicoes.add(cb.equal(root.get("caverna").get("id"), cavernaId));
            }
            if (orcamentoMinimo != null) {
                condicoes.add(cb.greaterThanOrEqualTo(root.get("orcamentoAprovado"), orcamentoMinimo));
            }

            boolean filtrarParticipantePorId = participanteId != null;
            boolean filtrarParticipantePorNome = participanteNome != null && !participanteNome.isBlank();

            if (filtrarParticipantePorId || filtrarParticipantePorNome) {
                query.distinct(true);
                Join<Expedicao, Participacao> participacaoJoin = root.join("participacoes", JoinType.INNER);
                Join<Participacao, Pessoa> pessoaJoin = participacaoJoin.join("pessoa", JoinType.INNER);

                if (filtrarParticipantePorId) {
                    condicoes.add(cb.equal(pessoaJoin.get("id"), participanteId));
                }
                if (filtrarParticipantePorNome) {
                    String padrao = "%" + participanteNome.trim().toLowerCase() + "%";
                    condicoes.add(cb.like(cb.lower(pessoaJoin.get("nome")), padrao));
                }
            }

            return cb.and(condicoes.toArray(new Predicate[0]));
        };
    }

    private static ExpedicaoResumo paraResumo(Expedicao expedicao) {
        return new ExpedicaoResumo(
                expedicao.getId(),
                expedicao.getCodigo(),
                expedicao.getTitulo(),
                expedicao.getCaverna().getNomeOficial(),
                expedicao.getInicioPrevisto(),
                expedicao.getTerminoPrevisto(),
                expedicao.getSituacao());
    }
}