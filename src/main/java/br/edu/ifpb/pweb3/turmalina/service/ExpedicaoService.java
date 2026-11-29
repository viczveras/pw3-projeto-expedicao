package br.edu.ifpb.pweb3.turmalina.service;

import br.edu.ifpb.pweb3.turmalina.dominio.Caverna;
import br.edu.ifpb.pweb3.turmalina.dominio.Expedicao;
import br.edu.ifpb.pweb3.turmalina.dominio.PlanoSeguranca;
import br.edu.ifpb.pweb3.turmalina.dominio.Setor;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoAtualizacao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoCriacao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoDetalhe;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoResumo;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.PlanoSegurancaDados;
import br.edu.ifpb.pweb3.turmalina.exception.ConflitoException;
import br.edu.ifpb.pweb3.turmalina.exception.RecursoNaoEncontradoException;
import br.edu.ifpb.pweb3.turmalina.mapper.ExpedicaoMapper;
import br.edu.ifpb.pweb3.turmalina.repository.CavernaRepository;
import br.edu.ifpb.pweb3.turmalina.repository.ExpedicaoRepository;
import br.edu.ifpb.pweb3.turmalina.repository.SetorRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
public class ExpedicaoService {

    private static final Set<String> ORDENAVEIS = Set.of("id", "codigo", "titulo", "situacao", "inicioPrevisto",
            "terminoPrevisto", "orcamentoAprovado", "maxParticipantes");

    private final ExpedicaoRepository repositorio;
    private final CavernaRepository cavernas;
    private final SetorRepository setores;
    private final ExpedicaoMapper mapper;

    public ExpedicaoService(ExpedicaoRepository repositorio, CavernaRepository cavernas, SetorRepository setores,
                            ExpedicaoMapper mapper) {
        this.repositorio = repositorio;
        this.cavernas = cavernas;
        this.setores = setores;
        this.mapper = mapper;
    }

    @Transactional
    public ExpedicaoDetalhe criar(ExpedicaoCriacao entrada) {
        if (repositorio.existsByCodigo(entrada.codigo())) {
            throw new ConflitoException("Já existe expedição com o código %s.".formatted(entrada.codigo()));
        }
        Expedicao expedicao = new Expedicao(entrada.codigo(), entrada.titulo(), entrada.objetivo(),
                carregarCaverna(entrada.cavernaId()), entrada.inicioPrevisto(), entrada.terminoPrevisto(),
                entrada.orcamentoAprovado(), entrada.maxParticipantes(), novoPlano(entrada.planoSeguranca()));
        carregarSetores(entrada.setorIds()).forEach(expedicao::abrangerSetor);
        return mapper.paraDetalhe(repositorio.save(expedicao), List.of());
    }

    @Transactional(readOnly = true)
    public Page<ExpedicaoResumo> listar(Pageable paginacao) {
        exigirPaginaAlcancavel(paginacao);
        exigirOrdenacaoValida(paginacao.getSort());
        return repositorio.findAll(paginacao).map(mapper::paraResumo);
    }

    @Transactional(readOnly = true)
    public ExpedicaoDetalhe buscar(Long id) {
        return detalhar(carregar(id));
    }

    @Transactional
    public ExpedicaoDetalhe atualizar(Long id, ExpedicaoAtualizacao entrada) {
        Expedicao expedicao = carregar(id);
        expedicao.atualizarDados(entrada.titulo(), entrada.objetivo(), entrada.inicioPrevisto(),
                entrada.terminoPrevisto(), entrada.orcamentoAprovado(), entrada.maxParticipantes());
        atualizarSetores(expedicao, entrada.setorIds());
        atualizarPlano(expedicao.getPlanoSeguranca(), entrada.planoSeguranca());
        return detalhar(expedicao);
    }

    @Transactional
    public void remover(Long id) {
        Expedicao expedicao = repositorio.findById(id).orElseThrow(() -> naoEncontrada(id));
        if (repositorio.possuiColeta(id)) {
            throw new ConflitoException("A expedição %d tem coletas e não pode ser removida.".formatted(id));
        }
        if (repositorio.possuiMovimentacao(id)) {
            throw new ConflitoException(
                    "A expedição %d tem movimentações de equipamento e não pode ser removida.".formatted(id));
        }
        repositorio.delete(expedicao);
    }

    private Expedicao carregar(Long id) {
        return repositorio.buscarComCavernaESetores(id).orElseThrow(() -> naoEncontrada(id));
    }

    private Caverna carregarCaverna(Long id) {
        return cavernas.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Caverna %d não encontrada.".formatted(id)));
    }

    private List<Setor> carregarSetores(Set<Long> ids) {
        List<Setor> encontrados = setores.findAllById(ids);
        TreeSet<Long> ausentes = new TreeSet<>(ids);
        encontrados.forEach(setor -> ausentes.remove(setor.getId()));
        if (!ausentes.isEmpty()) {
            throw new RecursoNaoEncontradoException("Setor %d não encontrado.".formatted(ausentes.first()));
        }
        return encontrados;
    }

    private void atualizarSetores(Expedicao expedicao, Set<Long> ids) {
        List<Setor> desejados = carregarSetores(ids);
        List.copyOf(expedicao.getSetores()).stream()
                .filter(setor -> !ids.contains(setor.getId()))
                .forEach(expedicao::deixarDeAbrangerSetor);
        desejados.forEach(expedicao::abrangerSetor);
    }

    private ExpedicaoDetalhe detalhar(Expedicao expedicao) {
        return mapper.paraDetalhe(expedicao, repositorio.listarParticipantes(expedicao.getId()));
    }

    private static PlanoSeguranca novoPlano(PlanoSegurancaDados dados) {
        return new PlanoSeguranca(dados.procedimentosEvacuacao(), dados.pontoEncontroExterno(),
                dados.tempoMaximoSemComunicacaoMin(), dados.telefoneEmergencia(), dados.necessitaEquipeMedica());
    }

    private static void atualizarPlano(PlanoSeguranca plano, PlanoSegurancaDados dados) {
        plano.atualizarDados(dados.procedimentosEvacuacao(), dados.pontoEncontroExterno(),
                dados.tempoMaximoSemComunicacaoMin(), dados.telefoneEmergencia(), dados.necessitaEquipeMedica());
    }

    private static void exigirPaginaAlcancavel(Pageable paginacao) {
        if (paginacao.getOffset() > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("A página solicitada está fora do alcance.");
        }
    }

    private static void exigirOrdenacaoValida(Sort ordenacao) {
        ordenacao.stream()
                .map(Sort.Order::getProperty)
                .filter(propriedade -> !ORDENAVEIS.contains(propriedade))
                .findFirst()
                .ifPresent(propriedade -> {
                    throw new IllegalArgumentException(
                            "Não é possível ordenar pela propriedade '%s'.".formatted(propriedade));
                });
    }

    private static RecursoNaoEncontradoException naoEncontrada(Long id) {
        return new RecursoNaoEncontradoException("Expedição %d não encontrada.".formatted(id));
    }
}
