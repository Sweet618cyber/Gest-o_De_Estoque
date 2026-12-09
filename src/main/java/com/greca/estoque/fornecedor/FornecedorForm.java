package com.greca.estoque.fornecedor;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dados que a tela envia. Separado da entidade para a tela não conseguir alterar campos internos. */
public class FornecedorForm {

    @NotBlank(message = "Informe o CPF ou CNPJ")
    private String documento;

    @NotBlank(message = "Informe a razão social")
    @Size(max = 150, message = "Máximo de 150 caracteres")
    private String razaoSocial;

    @Size(max = 150, message = "Máximo de 150 caracteres")
    private String nomeFantasia;

    @Size(max = 20, message = "Máximo de 20 caracteres")
    private String telefone;

    @Email(message = "E-mail inválido")
    @Size(max = 150, message = "Máximo de 150 caracteres")
    private String email;

    public static FornecedorForm de(Fornecedor f) {
        FornecedorForm form = new FornecedorForm();
        form.documento = f.getDocumentoFormatado();
        form.razaoSocial = f.getRazaoSocial();
        form.nomeFantasia = f.getNomeFantasia();
        form.telefone = f.getTelefone();
        form.email = f.getEmail();
        return form;
    }

    public String getDocumento() {
        return documento;
    }

    public void setDocumento(String documento) {
        this.documento = documento;
    }

    public String getRazaoSocial() {
        return razaoSocial;
    }

    public void setRazaoSocial(String razaoSocial) {
        this.razaoSocial = razaoSocial;
    }

    public String getNomeFantasia() {
        return nomeFantasia;
    }

    public void setNomeFantasia(String nomeFantasia) {
        this.nomeFantasia = nomeFantasia;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
