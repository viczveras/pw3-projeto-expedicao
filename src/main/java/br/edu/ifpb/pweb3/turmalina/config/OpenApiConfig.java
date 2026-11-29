package br.edu.ifpb.pweb3.turmalina.config;

import br.edu.ifpb.pweb3.turmalina.exception.CampoInvalido;
import br.edu.ifpb.pweb3.turmalina.exception.ErroResposta;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;

@Configuration
public class OpenApiConfig {

    public static final String BEARER = "bearerAuth";
    public static final String DADOS_INVALIDOS = "#/components/responses/DadosInvalidos";
    public static final String NAO_AUTENTICADO = "#/components/responses/NaoAutenticado";
    public static final String SEM_PERMISSAO = "#/components/responses/SemPermissao";
    public static final String NAO_ENCONTRADO = "#/components/responses/NaoEncontrado";
    public static final String CONFLITO = "#/components/responses/Conflito";
    public static final String ARQUIVO_GRANDE = "#/components/responses/ArquivoGrande";
    public static final String MIDIA_NAO_SUPORTADA = "#/components/responses/MidiaNaoSuportada";
    public static final String ERRO_INTERNO = "#/components/responses/ErroInterno";

    private static final Instant INSTANTE_EXEMPLO = Instant.parse("2026-12-02T14:05:31Z");

    @Bean
    public OpenAPI documentacao() {
        return new OpenAPI()
                .info(informacoes())
                .components(componentes())
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }

    private static Info informacoes() {
        return new Info()
                .title("TurmalinaPB - API de expedições científicas subterrâneas")
                .version("1.0.0")
                .description("""
                        API REST da etapa 2 do Projeto Turmalina PB, da disciplina Programação para a Web 3 \
                        (IFPB, Bacharelado em Engenharia de Software). \
                        Equipe: Victor Véras, Alan Borba e Ícaro Pontes.

                        Para testar as operações protegidas, obtenha um token em `POST /api/auth/login`, \
                        clique em **Authorize** e informe só o token, sem o prefixo `Bearer`.""");
    }

    private static Components componentes() {
        Components componentes = new Components()
                .addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Token JWT devolvido por POST /api/auth/login."))
                .addResponses("DadosInvalidos", resposta("Dados inválidos na requisição.",
                        exemplo(HttpStatus.BAD_REQUEST, "Há campos inválidos na requisição.", "/api/recursos",
                                List.of(new CampoInvalido("nome", "não deve estar em branco")))))
                .addResponses("NaoAutenticado", resposta("Token ausente, inválido ou expirado.",
                        exemplo(HttpStatus.UNAUTHORIZED, "Autenticação necessária ou token inválido.",
                                "/api/recursos", List.of())))
                .addResponses("SemPermissao", resposta("O perfil do usuário não permite a operação.",
                        exemplo(HttpStatus.FORBIDDEN,
                                "Acesso negado: você não possui permissão para realizar esta operação.",
                                "/api/recursos", List.of())))
                .addResponses("NaoEncontrado", resposta("Recurso inexistente.",
                        exemplo(HttpStatus.NOT_FOUND, "Recurso 999 não encontrado.", "/api/recursos/999", List.of())))
                .addResponses("Conflito", resposta("Conflito de unicidade, de integridade ou de regra de estado.",
                        exemplo(HttpStatus.CONFLICT,
                                "A operação viola uma restrição dos dados: registro duplicado ou ainda referenciado por outro.",
                                "/api/recursos", List.of())))
                .addResponses("ArquivoGrande", resposta("Arquivo acima do tamanho permitido.",
                        exemplo(HttpStatus.PAYLOAD_TOO_LARGE, "O arquivo excede o tamanho máximo permitido.",
                                "/api/recursos/1/arquivo", List.of())))
                .addResponses("MidiaNaoSuportada", resposta("Tipo de conteúdo da requisição não suportado.",
                        exemplo(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de conteúdo não suportado: text/plain.",
                                "/api/recursos/1/arquivo", List.of())))
                .addResponses("ErroInterno", resposta("Erro inesperado no servidor.",
                        exemplo(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno no servidor.", "/api/recursos",
                                List.of())));
        ModelConverters.getInstance(true).readAll(ErroResposta.class).forEach(componentes::addSchemas);
        return componentes;
    }

    private static ApiResponse resposta(String descricao, ErroResposta exemplo) {
        MediaType json = new MediaType()
                .schema(new Schema<>().$ref("#/components/schemas/ErroResposta"))
                .example(exemplo);
        return new ApiResponse()
                .description(descricao)
                .content(new Content().addMediaType(org.springframework.http.MediaType.APPLICATION_JSON_VALUE, json));
    }

    private static ErroResposta exemplo(HttpStatus status, String mensagem, String caminho,
                                        List<CampoInvalido> campos) {
        return new ErroResposta(INSTANTE_EXEMPLO, status.value(), status.getReasonPhrase(), mensagem, caminho, campos);
    }
}
