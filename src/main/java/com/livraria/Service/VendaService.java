package com.livraria.Service;

import com.livraria.DTO.PedidoVendaDTO;
import com.livraria.Exception.RegraNegocioException;
import com.livraria.Model.*;
import com.livraria.Repository.*;
import com.livraria.Util.ValidadorDominio;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class VendaService {

    @Autowired
    private PedidoRepository pedidoRepository;
    @Autowired
    private LivroRepository livroRepository;
    @Autowired
    private ClienteRepository clienteRepository;
    @Autowired
    private VendedorRepository vendedorRepository;
    @Autowired
    private FaturaRepository faturaRepository;

    @Transactional
    public Pedido registrarVendaLote(PedidoVendaDTO dto) {
        if (dto == null || dto.getItens() == null || dto.getItens().isEmpty()) {
            throw new RegraNegocioException("Validação Java: O carrinho está vazio.");
        }

        // 1. Valida identificação e endereço do cliente em Java
        String cpfFinal = ValidadorDominio.validarELimparCpf(dto.getCpfCliente());
        ValidadorDominio.validarNomeProprio(dto.getNomeCliente(), "Nome Completo do Cliente");
        ValidadorDominio.validarTextoObrigatorio(dto.getRuaCliente(), "Rua / Logradouro", 120);
        ValidadorDominio.validarNumeroEndereco(dto.getNumeroCliente());
        ValidadorDominio.validarTextoObrigatorio(dto.getBairroCliente(), "Bairro", 100);
        ValidadorDominio.validarTextoObrigatorio(dto.getCidadeCliente(), "Cidade", 100);
        ValidadorDominio.validarTextoObrigatorio(dto.getUfCliente(), "UF", 2);
        ValidadorDominio.validarTextoObrigatorio(dto.getCepCliente(), "CEP", 10);

        String ufFinal = dto.getUfCliente().trim().toUpperCase();
        if (!ufFinal.matches("^[A-Z]{2}$")) {
            throw new RegraNegocioException("Validação Java: A UF deve conter exatamente 2 letras (ex.: PE).");
        }

        if (dto.getCepCliente().matches(".*[a-zA-Z].*")) {
            throw new RegraNegocioException("Validação Java: O CEP não pode conter letras.");
        }
        String cepLimpo = dto.getCepCliente().replaceAll("\\D", "");
        if (cepLimpo.length() != 8) {
            throw new RegraNegocioException("Validação Java: O CEP deve conter exatamente 8 dígitos.");
        }

        // 2. Valida forma de pagamento e cartão em Java
        FormaPagamento formaPag = FormaPagamento.CARTAO;
        if (dto.getFormaPagamento() != null && dto.getFormaPagamento().trim().equalsIgnoreCase("PIX")) {
            formaPag = FormaPagamento.PIX;
        } else {
            ValidadorDominio.validarTextoObrigatorio(dto.getNumeroCartao(), "Número do Cartão", 25);
            if (dto.getNumeroCartao().matches(".*[a-zA-Z].*")) {
                throw new RegraNegocioException("Validação Java: O número do cartão não pode conter letras.");
            }
            String cartaoLimpo = dto.getNumeroCartao().replaceAll("\\D", "");
            if (cartaoLimpo.length() < 13 || cartaoLimpo.length() > 19) {
                throw new RegraNegocioException("Validação Java: O número do cartão deve conter entre 13 e 19 dígitos.");
            }
        }

        // 3. Valida estoque e quantidades de TODOS os itens antes de persistir
        for (var itemDto : dto.getItens()) {
            if (itemDto.getLivroId() == null) {
                throw new RegraNegocioException("Validação Java: ID do livro não informado no carrinho.");
            }
            ValidadorDominio.validarQuantidadePositiva(itemDto.getQuantidade(), "Quantidade do item");

            Livro livro = livroRepository.findById(itemDto.getLivroId())
                    .orElseThrow(() -> new RegraNegocioException("Validação Java: Livro não encontrado (ID: " + itemDto.getLivroId() + ")."));

            if (livro.getQuantidadeEstoque() == null || livro.getQuantidadeEstoque() < itemDto.getQuantidade()) {
                throw new RegraNegocioException(
                        "Validação Java: Estoque insuficiente para o livro '" + livro.getTitulo() + "' (Disponível: " + livro.getQuantidadeEstoque() + ")."
                );
            }
        }

        // 4. Busca ou cria o Cliente respeitando todas as colunas obrigatórias
        Cliente cliente = clienteRepository.findByCpf(cpfFinal)
                .orElseGet(() -> {
                    Cliente novo = new Cliente();
                    novo.setCpf(cpfFinal);
                    novo.setNome(dto.getNomeCliente().trim());
                    novo.setEmail(cpfFinal + "@cliente.livraria.com");
                    novo.setSenha("123456");
                    novo.setSexo("Outro");
                    novo.setRua(dto.getRuaCliente().trim());
                    novo.setNumero(dto.getNumeroCliente().trim());
                    novo.setBairro(dto.getBairroCliente().trim());
                    novo.setCidade(dto.getCidadeCliente().trim());
                    novo.setUf(ufFinal);
                    novo.setCep(dto.getCepCliente().trim());
                    return clienteRepository.save(novo);
                });

        cliente.setNome(dto.getNomeCliente().trim());
        cliente.setRua(dto.getRuaCliente().trim());
        cliente.setNumero(dto.getNumeroCliente().trim());
        cliente.setBairro(dto.getBairroCliente().trim());
        cliente.setCidade(dto.getCidadeCliente().trim());
        cliente.setUf(ufFinal);
        cliente.setCep(dto.getCepCliente().trim());
        cliente = clienteRepository.save(cliente);

        Pedido novoPedido = new Pedido();
        novoPedido.setCliente(cliente);
        novoPedido.setDataVenda(LocalDateTime.now());
        novoPedido.setFormaPagamento(formaPag);

        // 5. Associação opcional do Vendedor (valida se está ativo no sistema)
        if (dto.getVendedorIdentificador() != null && !dto.getVendedorIdentificador().isBlank()) {
            String docVendedor = dto.getVendedorIdentificador().trim();
            ValidadorDominio.validarTextoObrigatorio(docVendedor, "Identificador do Vendedor", 30);
            String docLimpo = docVendedor.replaceAll("\\D", "");

            Vendedor vendedor = vendedorRepository.findByCpfOuMatricula(docVendedor)
                    .or(() -> docLimpo.isEmpty() ? Optional.empty() : vendedorRepository.findByCpfOuMatricula(docLimpo))
                    .orElseThrow(() -> new RegraNegocioException("Validação Java: Vendedor não encontrado (" + docVendedor + ")."));

            if (Boolean.FALSE.equals(vendedor.getAtivo())) {
                throw new RegraNegocioException("Validação Java: Este vendedor encontra-se desligado e não pode registrar vendas.");
            }

            novoPedido.setVendedor(vendedor);
        }

        // Salva o pedido primeiro para gerar id_pedido
        Pedido pedidoSalvo = pedidoRepository.save(novoPedido);

        // 6. Baixa encapsulada no estoque (Livro.baixarEstoque) e montagem dos itens
        List<ItemPedido> listaItensPedido = new ArrayList<>();
        int numeroItem = 1;

        for (var itemDto : dto.getItens()) {
            Livro livro = livroRepository.findById(itemDto.getLivroId()).orElseThrow();
            livro.baixarEstoque(itemDto.getQuantidade());
            livroRepository.save(livro);

            ItemPedido itemPedido = new ItemPedido();
            itemPedido.setId(new ItemPedidoId(pedidoSalvo.getIdPedido(), numeroItem++));
            itemPedido.setPedido(pedidoSalvo);
            itemPedido.setLivro(livro);
            itemPedido.setQuantidade(itemDto.getQuantidade());
            itemPedido.setPrecoUnitario(livro.getPreco());

            listaItensPedido.add(itemPedido);
        }

        pedidoSalvo.setItens(listaItensPedido);
        pedidoSalvo = pedidoRepository.save(pedidoSalvo);

        // 7. Gera a Fatura vinculada ao pedido
        Fatura fatura = new Fatura();
        fatura.setPedido(pedidoSalvo);
        faturaRepository.save(fatura);

        return pedidoSalvo;
    }

    public List<Pedido> listarTodas() {
        return pedidoRepository.findAllComRelacionamentos();
    }
}