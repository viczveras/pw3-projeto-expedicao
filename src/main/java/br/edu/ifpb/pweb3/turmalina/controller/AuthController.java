package br.edu.ifpb.pweb3.turmalina.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.ifpb.pweb3.turmalina.dto.auth.LoginEntrada;
import br.edu.ifpb.pweb3.turmalina.dto.auth.TokenResposta;
import br.edu.ifpb.pweb3.turmalina.security.TokenService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    public AuthController(AuthenticationManager authenticationManager, TokenService tokenService) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResposta> login(@Valid @RequestBody LoginEntrada entrada) {
        Authentication autenticacao = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(entrada.login(), entrada.senha()));

        String token = tokenService.gerarToken(autenticacao);
        TokenResposta resposta = TokenResposta.bearer(token, tokenService.getExpiracaoSegundos());
        return ResponseEntity.ok(resposta);
    }
}