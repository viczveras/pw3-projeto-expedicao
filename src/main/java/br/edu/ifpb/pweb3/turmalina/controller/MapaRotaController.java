package br.edu.ifpb.pweb3.turmalina.controller;

import br.edu.ifpb.pweb3.turmalina.config.OpenApiConfig;
import br.edu.ifpb.pweb3.turmalina.dto.arquivo.ArquivoDownload;
import br.edu.ifpb.pweb3.turmalina.service.MapaRotaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/expedicoes/{expedicaoId}/plano-seguranca/mapa")
@Tag(name = "Mapa de rota", description = "Arquivo do mapa de rota do plano de segurança. "
        + "Download para qualquer perfil; envio para PESQUISADOR ou ADMINISTRADOR.")
@ApiResponse(responseCode = "400", ref = OpenApiConfig.DADOS_INVALIDOS)
@ApiResponse(responseCode = "401", ref = OpenApiConfig.NAO_AUTENTICADO)
@ApiResponse(responseCode = "404", ref = OpenApiConfig.NAO_ENCONTRADO)
@ApiResponse(responseCode = "500", ref = OpenApiConfig.ERRO_INTERNO)
public class MapaRotaController {

    private final MapaRotaService servico;

    public MapaRotaController(MapaRotaService servico) {
        this.servico = servico;
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Enviar mapa de rota",
            description = "Grava ou substitui o mapa. Aceita PNG, JPEG ou PDF de até 5 MB; "
                    + "o tipo é verificado pelo conteúdo do arquivo. "
                    + "Expedição CONCLUIDA ou CANCELADA resulta em 409.")
    @ApiResponse(responseCode = "204", description = "Mapa gravado.")
    @ApiResponse(responseCode = "403", ref = OpenApiConfig.SEM_PERMISSAO)
    @ApiResponse(responseCode = "409", ref = OpenApiConfig.CONFLITO)
    @ApiResponse(responseCode = "413", ref = OpenApiConfig.ARQUIVO_GRANDE)
    @ApiResponse(responseCode = "415", ref = OpenApiConfig.MIDIA_NAO_SUPORTADA)
    public ResponseEntity<Void> enviar(
            @Parameter(description = "Identificador da expedição.", example = "1") @PathVariable Long expedicaoId,
            @Parameter(description = "Arquivo PNG, JPEG ou PDF.") @RequestPart("arquivo") MultipartFile arquivo)
            throws IOException {
        servico.gravar(expedicaoId, arquivo.getBytes());
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Operation(summary = "Baixar mapa de rota",
            description = "Expedição inexistente ou sem mapa resulta em 404.")
    @ApiResponse(responseCode = "200", description = "Conteúdo do mapa.", content = {
            @Content(mediaType = MediaType.IMAGE_PNG_VALUE, schema = @Schema(type = "string", format = "binary")),
            @Content(mediaType = MediaType.IMAGE_JPEG_VALUE, schema = @Schema(type = "string", format = "binary")),
            @Content(mediaType = MediaType.APPLICATION_PDF_VALUE, schema = @Schema(type = "string", format = "binary"))})
    public ResponseEntity<byte[]> baixar(
            @Parameter(description = "Identificador da expedição.", example = "1") @PathVariable Long expedicaoId) {
        ArquivoDownload arquivo = servico.baixar(expedicaoId);
        ContentDisposition anexo = ContentDisposition.attachment().filename(arquivo.nome()).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(arquivo.mediaType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, anexo.toString())
                .body(arquivo.conteudo());
    }
}
