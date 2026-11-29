package br.edu.ifpb.pweb3.turmalina.dto.arquivo;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TipoMapaTest {

    @Test
    void identificaPelosPrimeirosBytes() {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1};
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        byte[] pdf = "%PDF-1.7".getBytes(StandardCharsets.US_ASCII);

        assertEquals(Optional.of(TipoMapa.PNG), TipoMapa.identificar(png));
        assertEquals(Optional.of(TipoMapa.JPEG), TipoMapa.identificar(jpeg));
        assertEquals(Optional.of(TipoMapa.PDF), TipoMapa.identificar(pdf));
    }

    @Test
    void naoIdentificaConteudoDesconhecidoVazioOuTruncado() {
        assertEquals(Optional.empty(), TipoMapa.identificar("texto".getBytes(StandardCharsets.US_ASCII)));
        assertEquals(Optional.empty(), TipoMapa.identificar(new byte[0]));
        assertEquals(Optional.empty(), TipoMapa.identificar(new byte[]{(byte) 0x89, 'P', 'N'}));
    }
}
