package com.livraria.Controller;

import com.livraria.Exception.RegraNegocioException;
import com.livraria.Model.Vendedor;
import com.livraria.Repository.PedidoRepository;
import com.livraria.Repository.VendedorRepository;
import com.livraria.Util.ValidadorDominio;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/vendedores")
@CrossOrigin(origins = "*")
public class VendedorController {

    @Autowired
    private VendedorRepository vendedorRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @GetMapping
    public List<Vendedor> listarTodos() {
        return vendedorRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Vendedor> buscarPorId(@PathVariable Long id) {
        return vendedorRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/buscar/{identificador}")
    public ResponseEntity<Vendedor> buscarPorCpfOuMatricula(@PathVariable String identificador) {
        ValidadorDominio.validarTextoObrigatorio(identificador, "CPF ou Matrícula", 30);
        String doc = identificador.trim();
        String docLimpo = doc.replaceAll("\\D", "");

        Vendedor vendedor = vendedorRepository.findByCpfOuMatricula(doc)
                .or(() -> docLimpo.isEmpty() ? Optional.empty() : vendedorRepository.findByCpfOuMatricula(docLimpo))
                .orElseThrow(() -> new RegraNegocioException("Validação Java: Vendedor não encontrado com o identificador informado."));

        if (Boolean.FALSE.equals(vendedor.getAtivo())) {
            throw new RegraNegocioException("Validação Java: Este funcionário encontra-se desligado e não possui acesso ao sistema.");
        }

        return ResponseEntity.ok(vendedor);
    }

    @PostMapping
    @Transactional
    public ResponseEntity<Vendedor> cadastrarVendedor(@RequestBody Vendedor novoVendedor) {
        String cpfLimpo = ValidadorDominio.validarELimparCpf(novoVendedor.getCpf());
        ValidadorDominio.validarNomeProprio(novoVendedor.getNome(), "Nome Completo");
        ValidadorDominio.validarTextoObrigatorio(novoVendedor.getMatricula(), "Matrícula", 30);
        ValidadorDominio.validarEmail(novoVendedor.getEmail());
        ValidadorDominio.validarValorPositivo(novoVendedor.getSalario(), "Salário");
        ValidadorDominio.validarData(novoVendedor.getDataEntrada(), "Data de Entrada");

        if (novoVendedor.getDataEntrada().isAfter(LocalDate.now())) {
            throw new RegraNegocioException("Validação Java: A data de entrada não pode ser futura.");
        }

        if (novoVendedor.getTelefones() != null && !novoVendedor.getTelefones().isEmpty()) {
            List<String> telefonesValidados = new ArrayList<>();
            for (String tel : novoVendedor.getTelefones()) {
                if (tel != null && !tel.trim().isEmpty()) {
                    telefonesValidados.add(ValidadorDominio.validarELimparTelefone(tel));
                }
            }
            novoVendedor.setTelefones(telefonesValidados);
        }

        novoVendedor.setCpf(cpfLimpo);
        novoVendedor.setNome(novoVendedor.getNome().trim());
        novoVendedor.setMatricula(novoVendedor.getMatricula().trim());
        novoVendedor.setEmail(novoVendedor.getEmail().trim());
        novoVendedor.setAtivo(true);

        if (vendedorRepository.findByCpfOuMatricula(cpfLimpo).isPresent()) {
            throw new RegraNegocioException("Validação Java: Já existe um funcionário cadastrado com este CPF.");
        }
        if (vendedorRepository.findByCpfOuMatricula(novoVendedor.getMatricula()).isPresent()) {
            throw new RegraNegocioException("Validação Java: Já existe um funcionário cadastrado com esta matrícula.");
        }

        if (novoVendedor.getSenha() == null || novoVendedor.getSenha().isBlank()) {
            novoVendedor.setSenha("123456");
        } else {
            ValidadorDominio.validarTextoObrigatorio(novoVendedor.getSenha(), "Senha", 60);
        }

        if (novoVendedor.getSupervisor() != null && novoVendedor.getSupervisor().getIdPessoa() != null) {
            vendedorRepository.findById(novoVendedor.getSupervisor().getIdPessoa())
                    .ifPresent(novoVendedor::setSupervisor);
        }

        return ResponseEntity.ok(vendedorRepository.save(novoVendedor));
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<Vendedor> atualizarVendedor(@PathVariable Long id, @RequestBody Vendedor dados) {
        Vendedor existente = vendedorRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("Validação Java: Vendedor não encontrado (ID: " + id + ")."));

        if (dados.getNome() != null) {
            ValidadorDominio.validarNomeProprio(dados.getNome(), "Nome Completo");
            existente.setNome(dados.getNome().trim());
        }
        if (dados.getEmail() != null) {
            ValidadorDominio.validarEmail(dados.getEmail());
            existente.setEmail(dados.getEmail().trim());
        }
        if (dados.getMatricula() != null) {
            ValidadorDominio.validarTextoObrigatorio(dados.getMatricula(), "Matrícula", 30);
            existente.setMatricula(dados.getMatricula().trim());
        }
        if (dados.getSalario() != null) {
            ValidadorDominio.validarValorPositivo(dados.getSalario(), "Salário");
            existente.setSalario(dados.getSalario());
        }
        if (dados.getDataEntrada() != null) {
            ValidadorDominio.validarData(dados.getDataEntrada(), "Data de Entrada");
            if (dados.getDataEntrada().isAfter(LocalDate.now())) {
                throw new RegraNegocioException("Validação Java: A data de entrada não pode ser futura.");
            }
            existente.setDataEntrada(dados.getDataEntrada());
        }
        if (dados.getAtivo() != null) {
            existente.setAtivo(dados.getAtivo());
        }

        return ResponseEntity.ok(vendedorRepository.save(existente));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<?> demitirVendedor(@PathVariable Long id) {
        Vendedor vendedor = vendedorRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("Validação Java: Vendedor não encontrado (ID: " + id + ")."));

        entityManager.createNativeQuery("UPDATE vendedor SET id_supervisor = NULL WHERE id_supervisor = :id")
                .setParameter("id", id)
                .executeUpdate();

        if (pedidoRepository.existsByVendedorIdPessoa(id)) {
            vendedor.setAtivo(false);
            vendedorRepository.save(vendedor);
            return ResponseEntity.ok(Map.of(
                    "tipo", "DESATIVADO",
                    "mensagem", "Funcionário desligado (inativado) com sucesso. O registro foi preservado para manter o histórico de vendas e faturas."
            ));
        }

        vendedorRepository.delete(vendedor);
        return ResponseEntity.ok(Map.of(
                "tipo", "EXCLUIDO",
                "mensagem", "Funcionário excluído definitivamente do sistema."
        ));
    }

    @PostMapping("/{id}/promover-admin")
    @Transactional
    public ResponseEntity<?> promoverParaAdministrador(@PathVariable Long id) {
        Vendedor vendedor = vendedorRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("Validação Java: Vendedor não encontrado (ID: " + id + ")."));

        entityManager.createNativeQuery("INSERT INTO administrador (id_pessoa) VALUES (:id) ON CONFLICT DO NOTHING")
                .setParameter("id", id)
                .executeUpdate();

        entityManager.createNativeQuery("UPDATE vendedor SET id_supervisor = NULL WHERE id_supervisor = :id")
                .setParameter("id", id)
                .executeUpdate();

        if (pedidoRepository.existsByVendedorIdPessoa(id)) {
            vendedor.setAtivo(false);
            vendedorRepository.save(vendedor);
        } else {
            entityManager.createNativeQuery("DELETE FROM vendedor WHERE id_pessoa = :id")
                    .setParameter("id", id)
                    .executeUpdate();
        }

        return ResponseEntity.ok(Map.of(
                "sucesso", true,
                "mensagem", vendedor.getNome() + " foi promovido(a) para Administrador(a)! Já pode acessar o painel administrativo com o e-mail " + vendedor.getEmail() + "."
        ));
    }
}