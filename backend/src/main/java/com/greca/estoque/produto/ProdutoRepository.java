package com.greca.estoque.produto;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    boolean existsByCodigo(String codigo);

    /** {@code termo} já vem como padrão LIKE em minúsculas, ex.: "%parafuso%" (ou "%%" para todos). */
    @Query("""
            select p from Produto p
            where lower(p.codigo) like :termo
               or lower(p.nome) like :termo
               or lower(coalesce(p.categoria, '')) like :termo
            order by p.nome""")
    List<Produto> buscar(@Param("termo") String termo);

    @Query("""
            select p from Produto p
            where p.ativo = :ativo
              and (lower(p.codigo) like :termo
                   or lower(p.nome) like :termo
                   or lower(coalesce(p.categoria, '')) like :termo)
            order by p.nome""")
    List<Produto> buscarPorStatus(@Param("termo") String termo, @Param("ativo") boolean ativo);

    long countByAtivoTrue();

    long countByAtivoTrueAndSaldoLessThanEqual(BigDecimal saldo);

    /** Painel: produtos ativos sem estoque (saldo <= 0), em ordem de nome. */
    List<Produto> findByAtivoTrueAndSaldoLessThanEqualOrderByNomeAsc(BigDecimal saldo, Limit limite);

    @Query("select distinct p.categoria from Produto p where p.categoria is not null order by p.categoria")
    List<String> listarCategorias();
}
