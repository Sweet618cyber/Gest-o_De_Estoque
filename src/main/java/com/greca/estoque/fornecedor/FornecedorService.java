package com.greca.estoque.fornecedor;

import com.greca.estoque.shared.Documento;
import com.greca.estoque.shared.FiltroStatus;
import com.greca.estoque.shared.RegraNegocioException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class FornecedorService {

    private final FornecedorRepository repository;

    public FornecedorService(FornecedorRepository repository) {
        this.repository = repository;
    }

    public List<Fornecedor> listar(String busca, FiltroStatus status) {
        String termo = FiltroStatus.padraoBusca(Documento.semMascaraSeForDocumento(busca));
        return switch (status) {
            case ATIVOS -> repository.buscarPorStatus(termo, true);
            case INATIVOS -> repository.buscarPorStatus(termo, false);
            case TODOS -> repository.buscar(termo);
        };
    }

    public Fornecedor buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fornecedor não encontrado"));
    }

    @Transactional
    public Fornecedor criar(FornecedorForm form) {
        String documento = validarDocumento(form.getDocumento());
        if (repository.existsByDocumento(documento)) {
            throw new RegraNegocioException("documento", "Já existe um fornecedor com este CPF/CNPJ");
        }
        Fornecedor fornecedor = new Fornecedor(documento, limpar(form.getRazaoSocial()),
                limpar(form.getNomeFantasia()), limpar(form.getTelefone()), limpar(form.getEmail()));
        return repository.save(fornecedor);
    }

    @Transactional
    public Fornecedor atualizar(Long id, FornecedorForm form) {
        Fornecedor fornecedor = buscar(id);
        String documento = validarDocumento(form.getDocumento());
        if (repository.existsByDocumentoAndIdNot(documento, id)) {
            throw new RegraNegocioException("documento", "Já existe outro fornecedor com este CPF/CNPJ");
        }
        fornecedor.atualizar(documento, limpar(form.getRazaoSocial()), limpar(form.getNomeFantasia()),
                limpar(form.getTelefone()), limpar(form.getEmail()));
        return fornecedor;
    }

    @Transactional
    public Fornecedor alterarStatus(Long id, boolean ativo) {
        Fornecedor fornecedor = buscar(id);
        if (ativo) {
            fornecedor.ativar();
        } else {
            fornecedor.inativar();
        }
        return fornecedor;
    }

    private String validarDocumento(String valor) {
        String documento = Documento.normalizar(valor);
        if (!Documento.valido(documento)) {
            throw new RegraNegocioException("documento", "CPF/CNPJ inválido");
        }
        return documento;
    }

    /** Tira espaços das pontas e troca texto vazio por null. */
    private static String limpar(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }
}
