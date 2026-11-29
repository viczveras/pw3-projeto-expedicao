package br.edu.ifpb.pweb3.turmalina.dto.arquivo;

import java.util.Arrays;
import java.util.Optional;

public enum TipoMapa {
    PNG("image/png", "png", 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A),
    JPEG("image/jpeg", "jpg", 0xFF, 0xD8, 0xFF),
    PDF("application/pdf", "pdf", '%', 'P', 'D', 'F', '-');

    private final String mediaType;
    private final String extensao;
    private final byte[] assinatura;

    TipoMapa(String mediaType, String extensao, int... assinatura) {
        this.mediaType = mediaType;
        this.extensao = extensao;
        this.assinatura = new byte[assinatura.length];
        for (int i = 0; i < assinatura.length; i++) {
            this.assinatura[i] = (byte) assinatura[i];
        }
    }

    public static Optional<TipoMapa> identificar(byte[] conteudo) {
        return Arrays.stream(values())
                .filter(tipo -> tipo.reconhece(conteudo))
                .findFirst();
    }

    public String mediaType() {
        return mediaType;
    }

    public String extensao() {
        return extensao;
    }

    private boolean reconhece(byte[] conteudo) {
        return conteudo.length >= assinatura.length
                && Arrays.equals(conteudo, 0, assinatura.length, assinatura, 0, assinatura.length);
    }
}
