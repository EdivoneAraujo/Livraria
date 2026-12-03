package com.livraria.Controller;

import com.livraria.Model.Livro;
import com.livraria.Service.LivroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/livros")
@CrossOrigin(origins = "*")
public class LivroController {

    @Autowired
    private LivroService livroService;

    @GetMapping
    public List<Livro> listarTodos() {
        return livroService.listarTodos();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Livro> buscarPorId(@PathVariable Long id) {
        return livroService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Livro> cadastrarLivro(@RequestBody Livro livro) {
        return ResponseEntity.ok(livroService.guardar(livro));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Livro> atualizarLivro(@PathVariable Long id, @RequestBody Livro livro) {
        return ResponseEntity.ok(livroService.atualizar(id, livro));
    }

    // Gestão de Compras / Reposição de Estoque
    @PostMapping("/{id}/comprar")
    public ResponseEntity<Livro> comprarReposicaoEstoque(
            @PathVariable Long id,
            @RequestBody Map<String, Integer> payload) {
        Integer quantidade = (payload != null) ? payload.get("quantidade") : null;
        return ResponseEntity.ok(livroService.registrarCompraReposicao(id, quantidade));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> excluirLivro(@PathVariable Long id) {
        livroService.eliminar(id);
        return ResponseEntity.ok("Livro excluído com sucesso.");
    }
}