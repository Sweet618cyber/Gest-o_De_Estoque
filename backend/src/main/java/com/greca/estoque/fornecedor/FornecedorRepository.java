package com.greca.estoque.fornecedor;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FornecedorRepository extends JpaRepository<Fornecedor, Long> {

    boolean existsByDocumento(String documento);

    boolean existsByDocumentoAndIdNot(String documento, Long id);

    /** {@code termo} já vem como padrão LIKE em minúsculas, ex.: "%greca%" (ou "%%" para todos). */
    @Query("""
            select f from Fornecedor f
            where lower(f.razaoSocial) like :termo
               or lower(coalesce(f.nomeFantasia, '')) like :termo
               or lower(f.documento) like :termo
            order by f.razaoSocial""")
    List<Fornecedor> buscar(@Param("termo") String termo);

    @Query("""
            select f from Fornecedor f
            where f.ativo = :ativo
              and (lower(f.razaoSocial) like :termo
                   or lower(coalesce(f.nomeFantasia, '')) like :termo
                   or lower(f.documento) like :termo)
            order by f.razaoSocial""")
    List<Fornecedor> buscarPorStatus(@Param("termo") String termo, @Param("ativo") boolean ativo);
}
