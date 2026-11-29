package br.edu.ifpb.pweb3.turmalina.dto.auth;

public record TokenResposta(
        String token,
        String tipo,
        long expiraEmSegundos) {

    public static TokenResposta bearer(String token, long expiraEmSegundos) {
        return new TokenResposta(token, "Bearer", expiraEmSegundos);
    }
}