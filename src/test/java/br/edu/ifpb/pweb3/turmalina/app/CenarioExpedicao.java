package br.edu.ifpb.pweb3.turmalina.app;

import br.edu.ifpb.pweb3.turmalina.dominio.Caverna;
import br.edu.ifpb.pweb3.turmalina.dominio.Equipamento;
import br.edu.ifpb.pweb3.turmalina.dominio.Expedicao;
import br.edu.ifpb.pweb3.turmalina.dominio.MovimentacaoEquipamento;
import br.edu.ifpb.pweb3.turmalina.dominio.Pesquisador;
import br.edu.ifpb.pweb3.turmalina.dominio.PlanoSeguranca;
import br.edu.ifpb.pweb3.turmalina.dominio.Setor;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.DatumGeodesico;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.EstadoEquipamento;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.NivelDificuldade;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.TipoEquipamento;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.Titulacao;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.UnidadeFederativa;
import br.edu.ifpb.pweb3.turmalina.dominio.valor.Endereco;
import br.edu.ifpb.pweb3.turmalina.dominio.valor.Localizacao;
import br.edu.ifpb.pweb3.turmalina.repository.ExpedicaoRepository;
import br.edu.ifpb.pweb3.turmalina.repository.ExpedicaoRepositoryImpl;
import jakarta.persistence.EntityManager;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.data.repository.core.support.RepositoryComposition.RepositoryFragments;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

final class CenarioExpedicao {

    static final LocalDateTime INICIO = LocalDateTime.of(2026, 10, 5, 7, 0);
    static final LocalDateTime TERMINO = LocalDateTime.of(2026, 10, 9, 18, 0);
    static final LocalDate HOJE = LocalDate.of(2026, 10, 1);
    static final BigDecimal DIARIA = new BigDecimal("120.00");

    private CenarioExpedicao() {
    }

    static Caverna caverna(EntityManager em, String nome, String... setores) {
        Caverna caverna = new Caverna(nome, "CAV-" + sufixo(20), "Cabaceiras", UnidadeFederativa.PB,
                new Localizacao(new BigDecimal("-7.489512"), new BigDecimal("-36.287431"), DatumGeodesico.SIRGAS_2000));
        for (String setor : setores) {
            caverna.adicionarSetor(new Setor(setor, NivelDificuldade.BAIXO, new BigDecimal("12.50"),
                    BigDecimal.TEN, false));
        }
        em.persist(caverna);
        return caverna;
    }

    static Expedicao expedicao(EntityManager em, Caverna caverna, LocalDateTime inicio, String orcamento) {
        Expedicao expedicao = new Expedicao("EXP-" + sufixo(12), "Levantamento da fauna cavernícola",
                "Registrar a fauna dos salões", caverna, inicio, inicio.plusDays(4), new BigDecimal(orcamento), 5,
                plano());
        em.persist(expedicao);
        return expedicao;
    }

    static Expedicao expedicao(EntityManager em, Caverna caverna) {
        return expedicao(em, caverna, INICIO, "12000.00");
    }

    static PlanoSeguranca plano() {
        return new PlanoSeguranca("Retornar pela galeria principal", "Portaria do parque", 120, "83999990000", true);
    }

    static Pesquisador pesquisador(EntityManager em, String nome) {
        Pesquisador pesquisador = new Pesquisador(nome,
                String.format("%011d", ThreadLocalRandom.current().nextLong(1L, 99_999_999_999L)),
                LocalDate.of(1985, 3, 14), "teste-" + UUID.randomUUID() + "@turmalina.org", "83999990001",
                new Endereco("Av. Primeiro de Maio", "720", null, "Jaguaribe", "João Pessoa", UnidadeFederativa.PB,
                        "58015-435"),
                "REG-" + sufixo(20), "Bioespeleologia", Titulacao.DOUTORADO, new BigDecimal("180.00"));
        em.persist(pesquisador);
        return pesquisador;
    }

    static MovimentacaoEquipamento movimentacao(EntityManager em, Expedicao expedicao) {
        Equipamento equipamento = new Equipamento("PAT-" + sufixo(8), "Lanterna de cabeça", TipoEquipamento.ILUMINACAO,
                "Petzl", new BigDecimal("899.90"), LocalDate.of(2025, 5, 10), false);
        em.persist(equipamento);
        MovimentacaoEquipamento movimentacao = new MovimentacaoEquipamento(expedicao, equipamento,
                pesquisador(em, "Caio Nóbrega"), Instant.parse("2026-10-05T10:00:00Z"),
                Instant.parse("2026-10-09T18:00:00Z"), EstadoEquipamento.BOM);
        em.persist(movimentacao);
        return movimentacao;
    }

    static ExpedicaoRepository repositorio(EntityManager em) {
        return new JpaRepositoryFactory(em).getRepository(ExpedicaoRepository.class,
                RepositoryFragments.just(new ExpedicaoRepositoryImpl(em)));
    }

    static String sufixo(int tamanho) {
        return UUID.randomUUID().toString().substring(0, tamanho);
    }
}
