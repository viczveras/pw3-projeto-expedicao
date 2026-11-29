package br.edu.ifpb.pweb3.turmalina.dto.expedicao;

import br.edu.ifpb.pweb3.turmalina.dominio.enums.CondicaoSetor;
import br.edu.ifpb.pweb3.turmalina.dominio.enums.NivelDificuldade;

public record SetorResumo(
        Long id,
        String denominacao,
        NivelDificuldade nivelDificuldade,
        CondicaoSetor condicaoCorrente) {
}
