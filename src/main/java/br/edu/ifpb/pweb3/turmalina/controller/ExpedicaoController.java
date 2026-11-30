package br.edu.ifpb.pweb3.turmalina.controller;

import br.edu.ifpb.pweb3.turmalina.config.OpenApiConfig;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoExpedicao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoAtualizacao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoCriacao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoDetalhe;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoFiltro;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoResumo;
import br.edu.ifpb.pweb3.turmalina.service.ExpedicaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.SortDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/expedicoes")
@Tag(name = "Expedições", description = "Expedições científicas. Leitura para qualquer perfil; "
        + "escrita e remoção para PESQUISADOR ou ADMINISTRADOR.")
@ApiResponse(responseCode = "401", ref = OpenApiConfig.NAO_AUTENTICADO)
@ApiResponse(responseCode = "500", ref = OpenApiConfig.ERRO_INTERNO)
public class ExpedicaoController {

    private final ExpedicaoService servico;

    public ExpedicaoController(ExpedicaoService servico) {
        this.servico = servico;
    }

    @PostMapping
    @Operation(summary = "Criar expedição",
            description = "A expedição nasce PLANEJADA. Caverna ou setor inexistente resulta em 404, "
                    + "setor de outra caverna em 400 e código já cadastrado em 409.")
    @ApiResponse(responseCode = "201", description = "Expedição criada.",
            headers = @Header(name = "Location", description = "URI da expedição criada.",
                    schema = @Schema(type = "string", format = "uri")))
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.DADOS_INVALIDOS)
    @ApiResponse(responseCode = "403", ref = OpenApiConfig.SEM_PERMISSAO)
    @ApiResponse(responseCode = "404", ref = OpenApiConfig.NAO_ENCONTRADO)
    @ApiResponse(responseCode = "409", ref = OpenApiConfig.CONFLITO)
    public ResponseEntity<ExpedicaoDetalhe> criar(@Valid @RequestBody ExpedicaoCriacao entrada) {
        ExpedicaoDetalhe criada = servico.criar(entrada);
        URI local = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criada.id())
                .toUri();
        return ResponseEntity.created(local).body(criada);
    }

    @GetMapping
    @Operation(summary = "Listar expedições",
            description = "Listagem paginada com filtros opcionais e combináveis. Sem filtros, traz todas. "
                    + "Ordenada por inicioPrevisto quando sort não é informado; ordenar por propriedade "
                    + "fora dos dados da expedição ou informar período invertido resulta em 400.")
    @ApiResponse(responseCode = "200", description = "Página de expedições.")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.DADOS_INVALIDOS)
    public Page<ExpedicaoResumo> listar(
            @Parameter(description = "Situação da expedição.")
            @RequestParam(required = false) SituacaoExpedicao situacao,
            @Parameter(description = "Início previsto a partir deste dia (AAAA-MM-DD).")
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate inicioDe,
            @Parameter(description = "Início previsto até este dia, inclusive (AAAA-MM-DD).")
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate inicioAte,
            @Parameter(description = "Identificador da caverna.")
            @RequestParam(required = false) Long cavernaId,
            @Parameter(description = "Orçamento aprovado mínimo, inclusive.")
            @RequestParam(required = false) BigDecimal orcamentoMinimo,
            @Parameter(description = "Identificador de uma pessoa participante.")
            @RequestParam(required = false) Long participanteId,
            @Parameter(description = "Trecho do nome de um participante, sem diferenciar maiúsculas.")
            @RequestParam(required = false) String participanteNome,
            @ParameterObject @SortDefault("inicioPrevisto") Pageable paginacao) {
        ExpedicaoFiltro filtro = new ExpedicaoFiltro(situacao, inicioDe, inicioAte, cavernaId, orcamentoMinimo,
                participanteId, participanteNome);
        return servico.listar(filtro, paginacao);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar expedição",
            description = "Traz caverna, setores, plano de segurança e participantes, sem os arquivos binários.")
    @ApiResponse(responseCode = "200", description = "Expedição encontrada.")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.DADOS_INVALIDOS)
    @ApiResponse(responseCode = "404", ref = OpenApiConfig.NAO_ENCONTRADO)
    public ExpedicaoDetalhe buscar(
            @Parameter(description = "Identificador da expedição.", example = "1") @PathVariable Long id) {
        return servico.buscar(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar expedição",
            description = "Substitui os dados, os setores e o plano de segurança; código, caverna e mapa de rota "
                    + "não mudam. Expedição CONCLUIDA ou CANCELADA, limite menor que os participantes já "
                    + "cadastrados ou retirada de setor com coleta resulta em 409.")
    @ApiResponse(responseCode = "200", description = "Expedição atualizada.")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.DADOS_INVALIDOS)
    @ApiResponse(responseCode = "403", ref = OpenApiConfig.SEM_PERMISSAO)
    @ApiResponse(responseCode = "404", ref = OpenApiConfig.NAO_ENCONTRADO)
    @ApiResponse(responseCode = "409", ref = OpenApiConfig.CONFLITO)
    public ExpedicaoDetalhe atualizar(
            @Parameter(description = "Identificador da expedição.", example = "3") @PathVariable Long id,
            @Valid @RequestBody ExpedicaoAtualizacao entrada) {
        return servico.atualizar(id, entrada);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('PESQUISADOR', 'ADMINISTRADOR')")
    @Operation(summary = "Remover expedição",
            description = "Remove também plano de segurança, autorizações, participações e relatório final. "
                    + "Expedição com coletas ou movimentações de equipamento resulta em 409.")
    @ApiResponse(responseCode = "204", description = "Expedição removida.")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.DADOS_INVALIDOS)
    @ApiResponse(responseCode = "403", ref = OpenApiConfig.SEM_PERMISSAO)
    @ApiResponse(responseCode = "404", ref = OpenApiConfig.NAO_ENCONTRADO)
    @ApiResponse(responseCode = "409", ref = OpenApiConfig.CONFLITO)
    public ResponseEntity<Void> remover(
            @Parameter(description = "Identificador da expedição.", example = "3") @PathVariable Long id) {
        servico.remover(id);
        return ResponseEntity.noContent().build();
    }
}
