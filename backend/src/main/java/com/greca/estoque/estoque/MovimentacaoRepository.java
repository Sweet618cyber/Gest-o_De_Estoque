package com.greca.estoque.estoque;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MovimentacaoRepository extends JpaRepository<Movimentacao, Long> {

    /** Mais recentes primeiro. */
    List<Movimentacao> findByProdutoIdOrderByCriadoEmDescIdDesc(Long produtoId);

    /** {@code termo} já vem como padrão LIKE em minúsculas (ex.: "%mouse%"). Período: [inicio, fim). */
    @Query("""
            select m from Movimentacao m join fetch m.produto p
            where m.criadoEm >= :inicio and m.criadoEm < :fim
              and (lower(p.nome) like :termo or lower(p.codigo) like :termo
                   or lower(coalesce(m.destino, '')) like :termo
                   or lower(coalesce(m.centroCusto, '')) like :termo
                   or lower(coalesce(m.responsavel, '')) like :termo)
            order by m.criadoEm desc, m.id desc""")
    List<Movimentacao> buscar(@Param("inicio") LocalDateTime inicio, @Param("fim") LocalDateTime fim,
                              @Param("termo") String termo, Limit limite);

    @Query("""
            select m from Movimentacao m join fetch m.produto p
            where m.tipo = :tipo
              and m.criadoEm >= :inicio and m.criadoEm < :fim
              and (lower(p.nome) like :termo or lower(p.codigo) like :termo
                   or lower(coalesce(m.destino, '')) like :termo
                   or lower(coalesce(m.centroCusto, '')) like :termo
                   or lower(coalesce(m.responsavel, '')) like :termo)
            order by m.criadoEm desc, m.id desc""")
    List<Movimentacao> buscarPorTipo(@Param("tipo") TipoMovimentacao tipo,
                                     @Param("inicio") LocalDateTime inicio, @Param("fim") LocalDateTime fim,
                                     @Param("termo") String termo, Limit limite);

    @Query("select distinct m.centroCusto from Movimentacao m where m.centroCusto is not null order by m.centroCusto")
    List<String> centrosDeCusto();

    @Query("select distinct m.destino from Movimentacao m where m.destino is not null order by m.destino")
    List<String> destinos();
}
