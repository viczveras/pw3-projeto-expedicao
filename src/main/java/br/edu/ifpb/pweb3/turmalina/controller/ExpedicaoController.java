package br.edu.ifpb.pweb3.turmalina.controller;

import br.edu.ifpb.pweb3.turmalina.dominio.enums.SituacaoExpedicao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoAtualizacao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoCriacao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoDetalhe;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoFiltro;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoResumo;
import br.edu.ifpb.pweb3.turmalina.service.ExpedicaoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.SortDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/expedicoes")
public class ExpedicaoController {

    private final ExpedicaoService servico;

    public ExpedicaoController(ExpedicaoService servico) {
        this.servico = servico;
    }

    @PostMapping
    public ResponseEntity<ExpedicaoDetalhe> criar(@Valid @RequestBody ExpedicaoCriacao entrada) {
        ExpedicaoDetalhe criada = servico.criar(entrada);
        URI local = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criada.id())
                .toUri();
        return ResponseEntity.created(local).body(criada);
    }

    @GetMapping
    public Page<ExpedicaoResumo> listar(
            @RequestParam(required = false) SituacaoExpedicao situacao,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate inicioDe,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate inicioAte,
            @RequestParam(required = false) Long cavernaId,
            @RequestParam(required = false) BigDecimal orcamentoMinimo,
            @RequestParam(required = false) Long participanteId,
            @RequestParam(required = false) String participanteNome,
            @SortDefault("inicioPrevisto") Pageable paginacao) {
        ExpedicaoFiltro filtro = new ExpedicaoFiltro(situacao, inicioDe, inicioAte, cavernaId, orcamentoMinimo,
                participanteId, participanteNome);
        return servico.listar(filtro, paginacao);
    }

    @GetMapping("/{id}")
    public ExpedicaoDetalhe buscar(@PathVariable Long id) {
        return servico.buscar(id);
    }

    @PutMapping("/{id}")
    public ExpedicaoDetalhe atualizar(@PathVariable Long id, @Valid @RequestBody ExpedicaoAtualizacao entrada) {
        return servico.atualizar(id, entrada);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('PESQUISADOR', 'ADMINISTRADOR')")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        servico.remover(id);
        return ResponseEntity.noContent().build();
    }
}
