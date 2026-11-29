package br.edu.ifpb.pweb3.turmalina.mapper;

import br.edu.ifpb.pweb3.turmalina.consulta.dto.ParticipanteResumo;
import br.edu.ifpb.pweb3.turmalina.dominio.Expedicao;
import br.edu.ifpb.pweb3.turmalina.dominio.PlanoSeguranca;
import br.edu.ifpb.pweb3.turmalina.dominio.Setor;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoDetalhe;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoResumo;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.PlanoSegurancaDados;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.SetorResumo;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Mapper(config = MapeamentoConfig.class, uses = CavernaMapper.class, injectionStrategy = InjectionStrategy.CONSTRUCTOR)
public interface ExpedicaoMapper {

    @Mapping(target = "possuiRelatorioFinal", expression = "java(expedicao.getRelatorioFinal().isPresent())")
    ExpedicaoDetalhe paraDetalhe(Expedicao expedicao, List<ParticipanteResumo> participantes);

    @Mapping(target = "cavernaId", source = "caverna.id")
    @Mapping(target = "cavernaNome", source = "caverna.nomeOficial")
    ExpedicaoResumo paraResumo(Expedicao expedicao);

    PlanoSegurancaDados paraPlano(PlanoSeguranca plano);

    SetorResumo paraSetor(Setor setor);

    default List<SetorResumo> paraSetores(Set<Setor> setores) {
        return setores.stream()
                .sorted(Comparator.comparing(Setor::getDenominacao))
                .map(this::paraSetor)
                .toList();
    }
}
