package br.edu.ifpb.pweb3.turmalina.controller;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.SortDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.edu.ifpb.pweb3.turmalina.config.OpenApiConfig;
import br.edu.ifpb.pweb3.turmalina.consulta.dto.ExpedicaoResumo;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoExpedicao;
import br.edu.ifpb.pweb3.turmalina.service.ExpedicaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/expedicoes")
@Tag(name = "Expedições", description = "Consulta e acompanhamento de expedições científicas subterrâneas.")
@ApiResponse(responseCode = "401", ref = OpenApiConfig.NAO_AUTENTICADO)
@ApiResponse(responseCode = "500", ref = OpenApiConfig.ERRO_INTERNO)
public class ExpedicaoController {

    private final ExpedicaoService servico;

    public ExpedicaoController(ExpedicaoService servico) {
        this.servico = servico;
    }

    @GetMapping
    @Operation(summary = "Listar expedições",
            description = "Listagem paginada com filtros opcionais combináveis por situação, período de início, "
                    + "caverna, orçamento mínimo e participante. Ordenada por inicioPrevisto quando sort não é informado.")
    @ApiResponse(responseCode = "200", description = "Página de expedições.")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.DADOS_INVALIDOS)
    public Page<ExpedicaoResumo> listar(
            @Parameter(description = "Situação atual da expedição.", example = "EM_ANDAMENTO")
            @RequestParam(required = false) SituacaoExpedicao situacao,
            @Parameter(description = "Data mínima de início previsto (ISO-8601).", example = "2026-08-01")
            @RequestParam(required = false) LocalDate inicioDe,
            @Parameter(description = "Data máxima de início previsto (ISO-8601).", example = "2026-12-31")
            @RequestParam(required = false) LocalDate inicioAte,
            @Parameter(description = "Identificador da caverna de destino.", example = "1")
            @RequestParam(required = false) Long cavernaId,
            @Parameter(description = "Valor mínimo do orçamento aprovado.", example = "20000.00")
            @RequestParam(required = false) BigDecimal orcamentoMinimo,
            @Parameter(description = "Identificador da pessoa participante.", example = "1")
            @RequestParam(required = false) Long participanteId,
            @Parameter(description = "Trecho do nome do participante (busca parcial sem distinção de maiúsculas).",
                    example = "Ana")
            @RequestParam(required = false) String participanteNome,
            @ParameterObject @SortDefault("inicioPrevisto") Pageable paginacao) {
        return servico.listar(
                situacao, inicioDe, inicioAte, cavernaId, orcamentoMinimo, participanteId, participanteNome, paginacao);
    }
}