package br.edu.ifpb.pweb3.turmalina.service;

import br.edu.ifpb.pweb3.turmalina.dominio.PlanoSeguranca;
import br.edu.ifpb.pweb3.turmalina.dto.arquivo.ArquivoDownload;
import br.edu.ifpb.pweb3.turmalina.dto.arquivo.TipoMapa;
import br.edu.ifpb.pweb3.turmalina.exception.ArquivoInvalidoException;
import br.edu.ifpb.pweb3.turmalina.exception.RecursoNaoEncontradoException;
import br.edu.ifpb.pweb3.turmalina.repository.PlanoSegurancaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MapaRotaService {

    private final PlanoSegurancaRepository repositorio;

    public MapaRotaService(PlanoSegurancaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Transactional
    public void gravar(Long expedicaoId, byte[] conteudo) {
        PlanoSeguranca plano = carregarPlano(expedicaoId);
        if (conteudo.length == 0) {
            throw new ArquivoInvalidoException("O arquivo do mapa está vazio.");
        }
        if (TipoMapa.identificar(conteudo).isEmpty()) {
            throw new ArquivoInvalidoException("O mapa deve ser um arquivo PNG, JPEG ou PDF.");
        }
        plano.substituirMapaRota(conteudo);
    }

    @Transactional(readOnly = true)
    public ArquivoDownload baixar(Long expedicaoId) {
        byte[] conteudo = carregarPlano(expedicaoId).getMapaRota();
        if (conteudo == null) {
            throw new RecursoNaoEncontradoException(
                    "A expedição %d não tem mapa de rota.".formatted(expedicaoId));
        }
        String nome = "mapa-rota-expedicao-" + expedicaoId;
        return TipoMapa.identificar(conteudo)
                .map(tipo -> new ArquivoDownload(nome + "." + tipo.extensao(), tipo.mediaType(), conteudo))
                .orElseGet(() -> new ArquivoDownload(nome, "application/octet-stream", conteudo));
    }

    private PlanoSeguranca carregarPlano(Long expedicaoId) {
        return repositorio.findByExpedicaoId(expedicaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Expedição %d não encontrada.".formatted(expedicaoId)));
    }
}
