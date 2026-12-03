package com.livraria.Controller;

import com.livraria.DTO.PedidoVendaDTO;
import com.livraria.Model.Livro;
import com.livraria.Model.Pedido;
import com.livraria.Repository.LivroRepository;
import com.livraria.Repository.PedidoRepository;
import com.livraria.Service.VendaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/vendas")
@CrossOrigin(origins = "*")
public class VendaController {

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private LivroRepository livroRepository;

    @Autowired
    private VendaService vendaService;

    @GetMapping("/vendedor/{matriculaOuCpf}")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Pedido>> listarVendasPorVendedor(@PathVariable String matriculaOuCpf) {
        return ResponseEntity.ok(pedidoRepository.findByVendedorCpfOuMatricula(matriculaOuCpf));
    }

    @PostMapping("/lote")
    public ResponseEntity<Pedido> registrarVendaLote(@RequestBody PedidoVendaDTO pedidoDto) {
        return ResponseEntity.ok(vendaService.registrarVendaLote(pedidoDto));
    }

    @GetMapping("/metricas")
    @Transactional(readOnly = true)
    public ResponseEntity<?> obterMetricas() {
        List<Pedido> pedidos = pedidoRepository.findAllComRelacionamentos();
        List<Livro> todosLivros = livroRepository.findAll();

        double totalFaturado = pedidos.stream()
                .mapToDouble(p -> p.getValorTotal() != null ? p.getValorTotal() : 0.0)
                .sum();
        long totalVendas = pedidos.size();

        // Total de vendas e faturamento do mês atual
        LocalDate hoje = LocalDate.now();
        List<Pedido> pedidosMes = pedidos.stream()
                .filter(p -> p.getDataVenda() != null
                        && p.getDataVenda().getYear() == hoje.getYear()
                        && p.getDataVenda().getMonth() == hoje.getMonth())
                .toList();

        double faturamentoMes = pedidosMes.stream()
                .mapToDouble(p -> p.getValorTotal() != null ? p.getValorTotal() : 0.0)
                .sum();

        // Contagem de unidades vendidas por título
        Map<String, Integer> vendasPorLivro = new HashMap<>();
        for (Livro l : todosLivros) {
            vendasPorLivro.put(l.getTitulo(), 0);
        }
        pedidos.stream()
                .filter(p -> p.getItens() != null)
                .flatMap(p -> p.getItens().stream())
                .forEach(item -> {
                    String titulo = (item.getLivro() != null && item.getLivro().getTitulo() != null)
                            ? item.getLivro().getTitulo() : "Desconhecido";
                    int qtd = (item.getQuantidade() != null) ? item.getQuantidade() : 0;
                    vendasPorLivro.merge(titulo, qtd, Integer::sum);
                });

        String produtoMaisVendido = vendasPorLivro.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .max(Map.Entry.comparingByValue())
                .map(e -> e.getKey() + " (" + e.getValue() + " unid.)")
                .orElse("Sem dados");

        String produtoMenosVendido = vendasPorLivro.entrySet().stream()
                .min(Map.Entry.comparingByValue())
                .map(e -> e.getKey() + " (" + e.getValue() + " unid.)")
                .orElse("Sem dados");

        // Melhor cliente (por número de pedidos)
        String melhorCliente = pedidos.stream()
                .collect(Collectors.groupingBy(
                        p -> (p.getCliente() != null && p.getCliente().getNome() != null) ? p.getCliente().getNome() : "Desconhecido",
                        Collectors.counting()
                ))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("Sem dados");

        // Dia do mês com mais vendas
        DateTimeFormatter fmtDia = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String diaMaisVendas = pedidos.stream()
                .filter(p -> p.getDataVenda() != null)
                .collect(Collectors.groupingBy(
                        p -> p.getDataVenda().toLocalDate(),
                        Collectors.counting()
                ))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(e -> e.getKey().format(fmtDia) + " (" + e.getValue() + " venda(s))")
                .orElse("Sem dados");

        Map<String, Object> metricas = new HashMap<>();
        metricas.put("totalFaturado", totalFaturado);
        metricas.put("totalVendas", totalVendas);
        metricas.put("totalVendasMes", pedidosMes.size());
        metricas.put("faturamentoMes", faturamentoMes);
        metricas.put("produtoMaisVendido", produtoMaisVendido);
        metricas.put("produtoMenosVendido", produtoMenosVendido);
        metricas.put("melhorCliente", melhorCliente);
        metricas.put("diaMaisVendas", diaMaisVendas);

        return ResponseEntity.ok(metricas);
    }

    @GetMapping("/pesquisar")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Pedido>> pesquisarVendas(@RequestParam(required = false) String livro) {
        if (livro == null || livro.trim().isEmpty()) {
            return ResponseEntity.ok(pedidoRepository.findAllComRelacionamentos());
        }
        return ResponseEntity.ok(pedidoRepository.pesquisarPorLivroOuCliente(livro));
    }

    @GetMapping("/cliente/{cpf}")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Pedido>> listarVendasPorCliente(@PathVariable String cpf) {
        String cpfLimpo = cpf.replaceAll("\\D", "");
        return ResponseEntity.ok(pedidoRepository.findByClienteDocumento(cpfLimpo));
    }
}