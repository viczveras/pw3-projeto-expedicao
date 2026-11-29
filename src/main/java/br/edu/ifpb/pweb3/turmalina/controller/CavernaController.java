package br.edu.ifpb.pweb3.turmalina.controller;

import br.edu.ifpb.pweb3.turmalina.config.OpenApiConfig;
import br.edu.ifpb.pweb3.turmalina.dto.caverna.CavernaDetalhe;
import br.edu.ifpb.pweb3.turmalina.dto.caverna.CavernaEntrada;
import br.edu.ifpb.pweb3.turmalina.dto.caverna.CavernaResumo;
import br.edu.ifpb.pweb3.turmalina.service.CavernaService;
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
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/cavernas")
@Tag(name = "Cavernas", description = "Cadastro de cavernas. Leitura para qualquer perfil; "
        + "escrita e remoção para PESQUISADOR ou ADMINISTRADOR.")
@ApiResponse(responseCode = "401", ref = OpenApiConfig.NAO_AUTENTICADO)
@ApiResponse(responseCode = "500", ref = OpenApiConfig.ERRO_INTERNO)
public class CavernaController {

    private final CavernaService servico;

    public CavernaController(CavernaService servico) {
        this.servico = servico;
    }

    @PostMapping
    @Operation(summary = "Criar caverna",
            description = "A caverna nasce com acesso permitido e sem inspeção. "
                    + "Código ambiental já cadastrado resulta em 409.")
    @ApiResponse(responseCode = "201", description = "Caverna criada.",
            headers = @Header(name = "Location", description = "URI da caverna criada.",
                    schema = @Schema(type = "string", format = "uri")))
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.DADOS_INVALIDOS)
    @ApiResponse(responseCode = "403", ref = OpenApiConfig.SEM_PERMISSAO)
    @ApiResponse(responseCode = "409", ref = OpenApiConfig.CONFLITO)
    public ResponseEntity<CavernaDetalhe> criar(@Valid @RequestBody CavernaEntrada entrada) {
        CavernaDetalhe criada = servico.criar(entrada);
        URI local = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criada.id())
                .toUri();
        return ResponseEntity.created(local).body(criada);
    }

    @GetMapping
    @Operation(summary = "Listar cavernas",
            description = "Listagem paginada, ordenada por nomeOficial quando sort não é informado. "
                    + "Ordenar por propriedade inexistente resulta em 400.")
    @ApiResponse(responseCode = "200", description = "Página de cavernas.")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.DADOS_INVALIDOS)
    public Page<CavernaResumo> listar(@ParameterObject @SortDefault("nomeOficial") Pageable paginacao) {
        return servico.listar(paginacao);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar caverna")
    @ApiResponse(responseCode = "200", description = "Caverna encontrada.")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.DADOS_INVALIDOS)
    @ApiResponse(responseCode = "404", ref = OpenApiConfig.NAO_ENCONTRADO)
    public CavernaDetalhe buscar(
            @Parameter(description = "Identificador da caverna.", example = "1") @PathVariable Long id) {
        return servico.buscar(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar caverna",
            description = "Substitui os dados cadastrais; altitude e extensão ausentes ficam nulas. "
                    + "Código ambiental de outra caverna resulta em 409.")
    @ApiResponse(responseCode = "200", description = "Caverna atualizada.")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.DADOS_INVALIDOS)
    @ApiResponse(responseCode = "403", ref = OpenApiConfig.SEM_PERMISSAO)
    @ApiResponse(responseCode = "404", ref = OpenApiConfig.NAO_ENCONTRADO)
    @ApiResponse(responseCode = "409", ref = OpenApiConfig.CONFLITO)
    public CavernaDetalhe atualizar(
            @Parameter(description = "Identificador da caverna.", example = "1") @PathVariable Long id,
            @Valid @RequestBody CavernaEntrada entrada) {
        return servico.atualizar(id, entrada);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('PESQUISADOR', 'ADMINISTRADOR')")
    @Operation(summary = "Remover caverna",
            description = "Remove também os setores. Caverna com expedições resulta em 409.")
    @ApiResponse(responseCode = "204", description = "Caverna removida.")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.DADOS_INVALIDOS)
    @ApiResponse(responseCode = "403", ref = OpenApiConfig.SEM_PERMISSAO)
    @ApiResponse(responseCode = "404", ref = OpenApiConfig.NAO_ENCONTRADO)
    @ApiResponse(responseCode = "409", ref = OpenApiConfig.CONFLITO)
    public ResponseEntity<Void> remover(
            @Parameter(description = "Identificador da caverna.", example = "1") @PathVariable Long id) {
        servico.remover(id);
        return ResponseEntity.noContent().build();
    }
}
