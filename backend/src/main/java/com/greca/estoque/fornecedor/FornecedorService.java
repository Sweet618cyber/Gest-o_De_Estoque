package com.greca.estoque.fornecedor;

import com.greca.estoque.shared.Documento;
import com.greca.estoque.shared.FiltroStatus;
import com.greca.estoque.shared.RegraNegocioException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.greca.estoque.shared.NaoEncontradoException;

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
                .orElseThrow(() -> new NaoEncontradoException("Fornecedor não encontrado"));
    }

    @Transactional
    public Fornecedor criar(FornecedorRequest req) {
        String documento = validarDocumento(req.documento());
        if (repository.existsByDocumento(documento)) {
            throw new RegraNegocioException("documento", "Já existe um fornecedor com este CPF/CNPJ");
        }
        Fornecedor fornecedor = new Fornecedor(documento, limpar(req.razaoSocial()),
                limpar(req.nomeFantasia()), limpar(req.telefone()), limpar(req.email()));
        return repository.save(fornecedor);
    }

    @Transactional
    public Fornecedor atualizar(Long id, FornecedorRequest req) {
        Fornecedor fornecedor = buscar(id);
        String documento = validarDocumento(req.documento());
        if (repository.existsByDocumentoAndIdNot(documento, id)) {
            throw new RegraNegocioException("documento", "Já existe outro fornecedor com este CPF/CNPJ");
        }
        fornecedor.atualizar(documento, limpar(req.razaoSocial()), limpar(req.nomeFantasia()),
                limpar(req.telefone()), limpar(req.email()));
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
