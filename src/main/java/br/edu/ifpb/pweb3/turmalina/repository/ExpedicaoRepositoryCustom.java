package br.edu.ifpb.pweb3.turmalina.repository;

import br.edu.ifpb.pweb3.turmalina.dominio.Expedicao;
import br.edu.ifpb.pweb3.turmalina.dto.expedicao.ExpedicaoFiltro;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ExpedicaoRepositoryCustom {

    Page<Expedicao> buscarComFiltros(ExpedicaoFiltro filtro, Pageable paginacao);
}
