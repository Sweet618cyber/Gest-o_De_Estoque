package com.greca.estoque.fornecedor;

import com.greca.estoque.shared.FiltroStatus;
import com.greca.estoque.shared.Formularios;
import com.greca.estoque.shared.RegraNegocioException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/fornecedores")
public class FornecedorController {

    private final FornecedorService service;

    public FornecedorController(FornecedorService service) {
        this.service = service;
    }

    @GetMapping
    public String listar(@RequestParam(defaultValue = "") String busca,
                         @RequestParam(defaultValue = "ativos") String status,
                         Model model) {
        FiltroStatus filtro = FiltroStatus.de(status);
        model.addAttribute("fornecedores", service.listar(busca, filtro));
        model.addAttribute("busca", busca);
        model.addAttribute("status", filtro.name().toLowerCase());
        return "fornecedores/lista";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        model.addAttribute("form", new FornecedorForm());
        model.addAttribute("id", null);
        return "fornecedores/form";
    }

    @PostMapping
    public String criar(@Valid @ModelAttribute("form") FornecedorForm form, BindingResult erros,
                        Model model, RedirectAttributes redirect) {
        if (!erros.hasErrors()) {
            try {
                Fornecedor criado = service.criar(form);
                redirect.addFlashAttribute("sucesso", "Fornecedor \"" + criado.getRazaoSocial() + "\" cadastrado.");
                return "redirect:/fornecedores";
            } catch (RegraNegocioException e) {
                Formularios.rejeitar(erros, e);
            }
        }
        model.addAttribute("id", null);
        return "fornecedores/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("form", FornecedorForm.de(service.buscar(id)));
        model.addAttribute("id", id);
        return "fornecedores/form";
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long id, @Valid @ModelAttribute("form") FornecedorForm form,
                            BindingResult erros, Model model, RedirectAttributes redirect) {
        if (!erros.hasErrors()) {
            try {
                Fornecedor atualizado = service.atualizar(id, form);
                redirect.addFlashAttribute("sucesso", "Fornecedor \"" + atualizado.getRazaoSocial() + "\" atualizado.");
                return "redirect:/fornecedores";
            } catch (RegraNegocioException e) {
                Formularios.rejeitar(erros, e);
            }
        }
        model.addAttribute("id", id);
        return "fornecedores/form";
    }

    @PostMapping("/{id}/status")
    public String alterarStatus(@PathVariable Long id, @RequestParam boolean ativo, RedirectAttributes redirect) {
        Fornecedor fornecedor = service.alterarStatus(id, ativo);
        redirect.addFlashAttribute("sucesso", "Fornecedor \"" + fornecedor.getRazaoSocial() + "\" "
                + (ativo ? "reativado." : "inativado."));
        return "redirect:/fornecedores";
    }
}
