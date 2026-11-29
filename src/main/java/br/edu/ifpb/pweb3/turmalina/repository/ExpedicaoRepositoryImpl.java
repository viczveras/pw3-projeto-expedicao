package br.edu.ifpb.pweb3.turmalina.repository;

import br.edu.ifpb.pweb3.turmalina.dominio.Expedicao;
import br.edu.ifpb.pweb3.turmalina.dominio.Participacao;
import br.edu.ifpb.pweb3.turmalina.dominio.Pessoa;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoFiltro;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.support.PageableExecutionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ExpedicaoRepositoryImpl implements ExpedicaoRepositoryCustom {

    private static final char ESCAPE = '!';

    private final EntityManager em;

    public ExpedicaoRepositoryImpl(EntityManager em) {
        this.em = em;
    }

    @Override
    public Page<Expedicao> buscarComFiltros(ExpedicaoFiltro filtro, Pageable paginacao) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Expedicao> consulta = cb.createQuery(Expedicao.class);
        Root<Expedicao> expedicao = consulta.from(Expedicao.class);
        expedicao.fetch("caverna");
        consulta.select(expedicao)
                .distinct(filtro.porParticipante())
                .where(predicados(filtro, expedicao, cb))
                .orderBy(ordenacao(paginacao.getSort(), expedicao, cb));

        TypedQuery<Expedicao> pagina = em.createQuery(consulta);
        if (paginacao.isPaged()) {
            pagina.setFirstResult((int) paginacao.getOffset()).setMaxResults(paginacao.getPageSize());
        }
        return PageableExecutionUtils.getPage(pagina.getResultList(), paginacao, () -> contar(filtro));
    }

    private long contar(ExpedicaoFiltro filtro) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Long> consulta = cb.createQuery(Long.class);
        Root<Expedicao> expedicao = consulta.from(Expedicao.class);
        consulta.select(filtro.porParticipante() ? cb.countDistinct(expedicao) : cb.count(expedicao))
                .where(predicados(filtro, expedicao, cb));
        return em.createQuery(consulta).getSingleResult();
    }

    private static Predicate[] predicados(ExpedicaoFiltro filtro, Root<Expedicao> expedicao, CriteriaBuilder cb) {
        List<Predicate> condicoes = new ArrayList<>();
        if (filtro.situacao() != null) {
            condicoes.add(cb.equal(expedicao.get("situacao"), filtro.situacao()));
        }
        if (filtro.inicioDe() != null) {
            condicoes.add(cb.greaterThanOrEqualTo(expedicao.get("inicioPrevisto"), filtro.inicioDe().atStartOfDay()));
        }
        if (filtro.inicioAte() != null) {
            condicoes.add(cb.lessThan(expedicao.get("inicioPrevisto"),
                    filtro.inicioAte().plusDays(1).atStartOfDay()));
        }
        if (filtro.cavernaId() != null) {
            condicoes.add(cb.equal(expedicao.get("caverna").get("id"), filtro.cavernaId()));
        }
        if (filtro.orcamentoMinimo() != null) {
            condicoes.add(cb.greaterThanOrEqualTo(expedicao.get("orcamentoAprovado"), filtro.orcamentoMinimo()));
        }
        if (filtro.porParticipante()) {
            Join<Expedicao, Participacao> participacao = expedicao.join("participacoes");
            if (filtro.participanteId() != null) {
                condicoes.add(cb.equal(participacao.get("pessoa").get("id"), filtro.participanteId()));
            }
            if (filtro.participanteNome() != null) {
                Join<Participacao, Pessoa> pessoa = participacao.join("pessoa");
                condicoes.add(cb.like(cb.lower(pessoa.get("nome")), contendo(filtro.participanteNome()), ESCAPE));
            }
        }
        return condicoes.toArray(Predicate[]::new);
    }

    private static List<Order> ordenacao(Sort sort, Root<Expedicao> expedicao, CriteriaBuilder cb) {
        List<Order> ordens = new ArrayList<>();
        for (Sort.Order ordem : sort) {
            Path<Object> campo = expedicao.get(ordem.getProperty());
            ordens.add(ordem.isAscending() ? cb.asc(campo) : cb.desc(campo));
        }
        ordens.add(cb.asc(expedicao.get("id")));
        return ordens;
    }

    private static String contendo(String texto) {
        String literal = texto.toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + literal + "%";
    }
}
