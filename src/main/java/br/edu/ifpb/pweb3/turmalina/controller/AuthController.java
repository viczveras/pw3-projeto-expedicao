package br.edu.ifpb.pweb3.turmalina.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.ifpb.pweb3.turmalina.config.OpenApiConfig;
import br.edu.ifpb.pweb3.turmalina.dto.auth.LoginEntrada;
import br.edu.ifpb.pweb3.turmalina.dto.auth.TokenResposta;
import br.edu.ifpb.pweb3.turmalina.security.TokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação", description = "Emissão de token JWT para acesso à API")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    public AuthController(AuthenticationManager authenticationManager, TokenService tokenService) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    @PostMapping("/login")
    @Operation(summary = "Autenticar usuário", description = "Valida login e senha e devolve um token Bearer JWT.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "Autenticação realizada com sucesso.")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.DADOS_INVALIDOS)
    @ApiResponse(responseCode = "401", ref = OpenApiConfig.NAO_AUTENTICADO)
    public ResponseEntity<TokenResposta> login(@Valid @RequestBody LoginEntrada entrada) {
        Authentication autenticacao = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(entrada.login(), entrada.senha()));

        String token = tokenService.gerarToken(autenticacao);
        TokenResposta resposta = TokenResposta.bearer(token, tokenService.getExpiracaoSegundos());
        return ResponseEntity.ok(resposta);
    }
}