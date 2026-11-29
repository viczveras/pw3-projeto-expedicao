package br.edu.ifpb.pweb3.turmalina.dto.expedicao;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExpedicaoEntradaTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 10, 5, 7, 0);
    private static final LocalDateTime TERMINO = LocalDateTime.of(2026, 10, 9, 18, 0);
    private static final PlanoSegurancaDados PLANO = new PlanoSegurancaDados("Retornar pela galeria principal",
            "Portaria do parque", 120, "83999990000", true);

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void iniciar() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void encerrar() {
        fabrica.close();
    }

    @Test
    void aceitaCriacaoEAtualizacaoNosLimitesDasColunas() {
        assertEquals(List.of(), campos(new ExpedicaoCriacao("c".repeat(20), "t".repeat(150), "o".repeat(2000), 1L,
                INICIO, TERMINO, new BigDecimal("9999999999.99"), 1, Set.of(1L, 2L),
                new PlanoSegurancaDados("p".repeat(5000), "e".repeat(200), 1, "9".repeat(20), false))));
        assertEquals(List.of(), campos(new ExpedicaoAtualizacao("t".repeat(150), "o".repeat(2000), INICIO, TERMINO,
                BigDecimal.ZERO, 1, Set.of(), PLANO)));
    }

    @Test
    void rejeitaCriacaoSemNenhumCampo() {
        assertEquals(List.of("cavernaId", "codigo", "inicioPrevisto", "maxParticipantes", "objetivo",
                        "orcamentoAprovado", "planoSeguranca", "setorIds", "terminoPrevisto", "titulo"),
                campos(new ExpedicaoCriacao(null, null, null, null, null, null, null, null, null, null)));
    }

    @Test
    void rejeitaAtualizacaoSemNenhumCampo() {
        assertEquals(List.of("inicioPrevisto", "maxParticipantes", "objetivo", "orcamentoAprovado", "planoSeguranca",
                        "setorIds", "terminoPrevisto", "titulo"),
                campos(new ExpedicaoAtualizacao(null, null, null, null, null, null, null, null)));
    }

    @Test
    void rejeitaCriacaoForaDosLimites() {
        assertEquals(List.of("cavernaId", "codigo", "maxParticipantes", "objetivo", "orcamentoAprovado", "titulo"),
                campos(new ExpedicaoCriacao("c".repeat(21), "t".repeat(151), "o".repeat(2001), 0L, INICIO, TERMINO,
                        new BigDecimal("-0.01"), 0, Set.of(), PLANO)));
    }

    @Test
    void rejeitaAtualizacaoForaDosLimites() {
        assertEquals(List.of("maxParticipantes", "objetivo", "titulo"),
                campos(new ExpedicaoAtualizacao(" ", "o".repeat(2001), INICIO, TERMINO, BigDecimal.TEN, -1, Set.of(),
                        PLANO)));
        assertEquals(List.of("titulo"), campos(new ExpedicaoAtualizacao("t".repeat(151), "Objetivo", INICIO, TERMINO,
                BigDecimal.TEN, 5, Set.of(), PLANO)));
    }

    @Test
    void validaOOrcamentoNasDuasEntradas() {
        for (String invalido : List.of("-0.01", "10.001", "10000000000")) {
            BigDecimal orcamento = new BigDecimal(invalido);
            assertEquals(List.of("orcamentoAprovado"), campos(criacao(orcamento, Set.of(), PLANO)), invalido);
            assertEquals(List.of("orcamentoAprovado"), campos(atualizacao(orcamento, Set.of(), PLANO)), invalido);
        }
    }

    @Test
    void validaCadaIdentificadorDeSetorNasDuasEntradas() {
        for (Long invalido : Arrays.asList(null, 0L, -1L)) {
            Set<Long> ids = new HashSet<>(Arrays.asList(1L, invalido));
            assertEquals(List.of("setorIds[].<iterable element>"), campos(criacao(BigDecimal.TEN, ids, PLANO)));
            assertEquals(List.of("setorIds[].<iterable element>"), campos(atualizacao(BigDecimal.TEN, ids, PLANO)));
        }
    }

    @Test
    void validaOPlanoDeSegurancaAninhadoNasDuasEntradas() {
        PlanoSegurancaDados vazio = new PlanoSegurancaDados(" ", null, null, "", null);
        PlanoSegurancaDados foraDosLimites = new PlanoSegurancaDados("Procedimento", "e".repeat(201), 0,
                "9".repeat(21), true);
        List<String> obrigatorios = List.of("planoSeguranca.necessitaEquipeMedica",
                "planoSeguranca.pontoEncontroExterno", "planoSeguranca.procedimentosEvacuacao",
                "planoSeguranca.telefoneEmergencia", "planoSeguranca.tempoMaximoSemComunicacaoMin");
        List<String> limitados = List.of("planoSeguranca.pontoEncontroExterno", "planoSeguranca.telefoneEmergencia",
                "planoSeguranca.tempoMaximoSemComunicacaoMin");

        assertEquals(obrigatorios, campos(criacao(BigDecimal.TEN, Set.of(), vazio)));
        assertEquals(obrigatorios, campos(atualizacao(BigDecimal.TEN, Set.of(), vazio)));
        assertEquals(limitados, campos(criacao(BigDecimal.TEN, Set.of(), foraDosLimites)));
        assertEquals(limitados, campos(atualizacao(BigDecimal.TEN, Set.of(), foraDosLimites)));
    }

    private static ExpedicaoCriacao criacao(BigDecimal orcamento, Set<Long> setorIds, PlanoSegurancaDados plano) {
        return new ExpedicaoCriacao("EXP-1", "Título", "Objetivo", 1L, INICIO, TERMINO, orcamento, 5, setorIds, plano);
    }

    private static ExpedicaoAtualizacao atualizacao(BigDecimal orcamento, Set<Long> setorIds,
                                                    PlanoSegurancaDados plano) {
        return new ExpedicaoAtualizacao("Título", "Objetivo", INICIO, TERMINO, orcamento, 5, setorIds, plano);
    }

    private static List<String> campos(Object entrada) {
        return validador.validate(entrada).stream()
                .map(violacao -> violacao.getPropertyPath().toString())
                .sorted()
                .toList();
    }
}
