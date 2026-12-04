package com.livraria.Service;

import com.livraria.Exception.RegraNegocioException;
import com.livraria.Model.Autor;
import com.livraria.Model.Livro;
import com.livraria.Repository.AutorRepository;
import com.livraria.Repository.ItemPedidoRepository;
import com.livraria.Repository.LivroRepository;
import com.livraria.Util.ValidadorDominio;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class LivroService {

    @Autowired
    private LivroRepository livroRepository;

    @Autowired
    private AutorRepository autorRepository;

    @Autowired
    private ItemPedidoRepository itemPedidoRepository;

    public List<Livro> listarTodos() {
        return livroRepository.findAll();
    }

    public Optional<Livro> buscarPorId(Long id) {
        return livroRepository.findById(id);
    }

    @Transactional
    public Livro guardar(Livro livro) {
        validarCamposLivro(livro);
        livro.setTitulo(livro.getTitulo().trim());
        livro.setTematica(livro.getTematica().trim());

        if (livro.getEstoqueMinimo() == null) {
            livro.setEstoqueMinimo(5);
        } else {
            ValidadorDominio.validarQuantidadePositiva(livro.getEstoqueMinimo(), "Estoque Mínimo");
        }

        if (livro.getImagem() == null || livro.getImagem().isBlank()) {
            livro.setImagem("img/capa.png");
        } else {
            ValidadorDominio.validarTextoObrigatorio(livro.getImagem(), "Caminho da Imagem", 255);
            livro.setImagem(livro.getImagem().trim());
        }

        livro.setAutores(resolverAutores(livro.getAutores()));
        return livroRepository.save(livro);
    }

    @Transactional
    public Livro atualizar(Long id, Livro dadosAtualizados) {
        Livro existente = livroRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("Validação Java: Livro não encontrado (ID: " + id + ")."));

        validarCamposLivro(dadosAtualizados);

        existente.setTitulo(dadosAtualizados.getTitulo().trim());
        existente.setTematica(dadosAtualizados.getTematica().trim());
        existente.setPreco(dadosAtualizados.getPreco());
        existente.setQuantidadeEstoque(dadosAtualizados.getQuantidadeEstoque());

        if (dadosAtualizados.getEstoqueMinimo() != null) {
            ValidadorDominio.validarQuantidadePositiva(dadosAtualizados.getEstoqueMinimo(), "Estoque Mínimo");
            existente.setEstoqueMinimo(dadosAtualizados.getEstoqueMinimo());
        }

        if (dadosAtualizados.getImagem() != null && !dadosAtualizados.getImagem().isBlank()) {
            ValidadorDominio.validarTextoObrigatorio(dadosAtualizados.getImagem(), "Caminho da Imagem", 255);
            existente.setImagem(dadosAtualizados.getImagem().trim());
        }

        existente.setAutores(resolverAutores(dadosAtualizados.getAutores()));
        return livroRepository.save(existente);
    }

    // Gestão de Compras / Reposição de Estoque
    @Transactional
    public Livro registrarCompraReposicao(Long idLivro, Integer quantidadeComprada) {
        ValidadorDominio.validarQuantidadePositiva(quantidadeComprada, "Quantidade de Reposição");

        Livro livro = livroRepository.findById(idLivro)
                .orElseThrow(() -> new RegraNegocioException("Validação Java: Livro não encontrado para reposição (ID: " + idLivro + ")."));

        livro.reporEstoque(quantidadeComprada);
        return livroRepository.save(livro);
    }

    @Transactional
    public void eliminar(Long id) {
        Livro livro = livroRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("Validação Java: Livro não encontrado para exclusão (ID: " + id + ")."));

        if (itemPedidoRepository.existsByLivroIdLivro(id)) {
            throw new RegraNegocioException(
                    "Validação Java: Este livro já possui pedidos/faturas vinculadas e não pode ser excluído. Edite-o e zere o estoque para ocultá-lo da vitrine."
            );
        }

        livro.getAutores().clear();
        livroRepository.save(livro);
        livroRepository.delete(livro);
    }

    private void validarCamposLivro(Livro livro) {
        if (livro == null) {
            throw new RegraNegocioException("Validação Java: Os dados do livro não foram enviados.");
        }
        ValidadorDominio.validarTextoObrigatorio(livro.getTitulo(), "Título do Livro", 150);
        ValidadorDominio.validarTextoObrigatorio(livro.getTematica(), "Temática", 100);
        ValidadorDominio.validarValorPositivo(livro.getPreco(), "Preço");
        ValidadorDominio.validarNaoNegativo(livro.getQuantidadeEstoque(), "Quantidade em Estoque");

        if (livro.getAutores() == null || livro.getAutores().isEmpty()) {
            throw new RegraNegocioException("Validação Java: O livro deve possuir pelo menos um autor.");
        }
    }

    private Set<Autor> resolverAutores(Set<Autor> autoresRecebidos) {
        Set<Autor> autoresResolvidos = new HashSet<>();
        for (Autor autorRecebido : autoresRecebidos) {
            if (autorRecebido.getIdAutor() != null) {
                Autor autorExistente = autorRepository.findById(autorRecebido.getIdAutor())
                        .orElseThrow(() -> new RegraNegocioException("Validação Java: Autor não encontrado (ID: " + autorRecebido.getIdAutor() + ")."));
                autoresResolvidos.add(autorExistente);
            } else if (autorRecebido.getNome() != null && !autorRecebido.getNome().isBlank()) {
                ValidadorDominio.validarNomeProprio(autorRecebido.getNome(), "Nome do Autor");
                String nomeAutor = autorRecebido.getNome().trim();
                Autor autor = autorRepository.findByNomeIgnoreCase(nomeAutor)
                        .orElseGet(() -> autorRepository.save(new Autor(nomeAutor)));
                autoresResolvidos.add(autor);
            } else {
                throw new RegraNegocioException("Validação Java: Informe o nome válido de cada autor.");
            }
        }
        return autoresResolvidos;
    }
}