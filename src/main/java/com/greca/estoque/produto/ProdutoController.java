package com.greca.estoque.produto;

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
@RequestMapping("/produtos")
public class ProdutoController {

    private final ProdutoService service;

    public ProdutoController(ProdutoService service) {
        this.service = service;
    }

    @GetMapping
    public String listar(@RequestParam(defaultValue = "") String busca,
                         @RequestParam(defaultValue = "ativos") String status,
                         Model model) {
        FiltroStatus filtro = FiltroStatus.de(status);
        model.addAttribute("produtos", service.listar(busca, filtro));
        model.addAttribute("busca", busca);
        model.addAttribute("status", filtro.name().toLowerCase());
        return "produtos/lista";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        return mostrarForm(model, new ProdutoForm(), null);
    }

    @PostMapping
    public String criar(@Valid @ModelAttribute("form") ProdutoForm form, BindingResult erros,
                        Model model, RedirectAttributes redirect) {
        if (!erros.hasErrors()) {
            try {
                Produto criado = service.criar(form);
                redirect.addFlashAttribute("sucesso", "Produto \"" + criado.getNome() + "\" cadastrado.");
                return "redirect:/produtos";
            } catch (RegraNegocioException e) {
                Formularios.rejeitar(erros, e);
            }
        }
        return mostrarForm(model, form, null);
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        return mostrarForm(model, ProdutoForm.de(service.buscar(id)), id);
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long id, @Valid @ModelAttribute("form") ProdutoForm form,
                            BindingResult erros, Model model, RedirectAttributes redirect) {
        // O código não é editável: mantém o gravado, mesmo que a requisição traga outro valor.
        form.setCodigo(service.buscar(id).getCodigo());
        if (!erros.hasErrors()) {
            try {
                Produto atualizado = service.atualizar(id, form);
                redirect.addFlashAttribute("sucesso", "Produto \"" + atualizado.getNome() + "\" atualizado.");
                return "redirect:/produtos";
            } catch (RegraNegocioException e) {
                Formularios.rejeitar(erros, e);
            }
        }
        return mostrarForm(model, form, id);
    }

    @PostMapping("/{id}/status")
    public String alterarStatus(@PathVariable Long id, @RequestParam boolean ativo, RedirectAttributes redirect) {
        Produto produto = service.alterarStatus(id, ativo);
        redirect.addFlashAttribute("sucesso", "Produto \"" + produto.getNome() + "\" "
                + (ativo ? "reativado." : "inativado."));
        return "redirect:/produtos";
    }

    private String mostrarForm(Model model, ProdutoForm form, Long id) {
        model.addAttribute("form", form);
        model.addAttribute("id", id);
        model.addAttribute("unidades", Unidade.values());
        model.addAttribute("categorias", service.categorias());
        return "produtos/form";
    }
}
