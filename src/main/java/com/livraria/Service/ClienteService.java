package com.livraria.Service;

import com.livraria.DTO.CadastroClienteDTO;
import com.livraria.Exception.RegraNegocioException;
import com.livraria.Model.Cliente;
import com.livraria.Repository.ClienteRepository;
import com.livraria.Repository.PedidoRepository;
import com.livraria.Util.ValidadorDominio;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ClienteService {

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    public List<Cliente> listarTodos() {
        return clienteRepository.findAll();
    }

    public Optional<Cliente> buscarPorId(Long id) {
        return clienteRepository.findById(id);
    }

    public Optional<Cliente> buscarPorCpf(String cpf) {
        String cpfLimpo = cpf != null ? cpf.replaceAll("\\D", "") : "";
        return clienteRepository.findByCpf(cpfLimpo);
    }

    private List<String> validarTelefones(List<String> telefones) {
        List<String> limpos = new ArrayList<>();
        if (telefones != null) {
            for (String tel : telefones) {
                if (tel != null && !tel.trim().isEmpty()) {
                    limpos.add(ValidadorDominio.validarELimparTelefone(tel));
                }
            }
        }
        return limpos;
    }

    private String validarCep(String cep) {
        ValidadorDominio.validarTextoObrigatorio(cep, "CEP", 10);
        if (cep.matches(".*[a-zA-Z].*")) {
            throw new RegraNegocioException("Validação Java: O CEP não pode conter letras.");
        }
        String cepLimpo = cep.replaceAll("\\D", "");
        if (cepLimpo.length() != 8) {
            throw new RegraNegocioException("Validação Java: O CEP deve conter exatamente 8 dígitos.");
        }
        return cep.trim();
    }

    @Transactional
    public Cliente atualizar(Long id, CadastroClienteDTO dto) {
        Cliente existente = clienteRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("Validação Java: Cliente não encontrado (ID: " + id + ")."));

        ValidadorDominio.validarNomeProprio(dto.getNome(), "Nome Completo");
        ValidadorDominio.validarEmail(dto.getEmail());
        ValidadorDominio.validarTextoObrigatorio(dto.getRua(), "Rua", 120);
        ValidadorDominio.validarNumeroEndereco(dto.getNumero());
        ValidadorDominio.validarTextoObrigatorio(dto.getBairro(), "Bairro", 100);
        ValidadorDominio.validarTextoObrigatorio(dto.getCidade(), "Cidade", 100);
        ValidadorDominio.validarTextoObrigatorio(dto.getUf(), "UF", 2);
        String cepValidado = validarCep(dto.getCep());

        String ufLimpa = dto.getUf().trim().toUpperCase();
        if (!ufLimpa.matches("^[A-Z]{2}$")) {
            throw new RegraNegocioException("Validação Java: A UF deve conter exatamente 2 letras (ex.: PE).");
        }

        Optional<Cliente> clienteComMesmoEmail = clienteRepository.findByEmail(dto.getEmail().trim());
        if (clienteComMesmoEmail.isPresent() && !clienteComMesmoEmail.get().getIdPessoa().equals(id)) {
            throw new RegraNegocioException("Validação Java: Já existe outro cliente cadastrado com este e-mail.");
        }

        existente.setNome(dto.getNome().trim());
        existente.setEmail(dto.getEmail().trim());
        if (dto.getSexo() != null && !dto.getSexo().isBlank()) {
            ValidadorDominio.validarTextoObrigatorio(dto.getSexo(), "Sexo", 20);
            existente.setSexo(dto.getSexo().trim());
        }
        if (dto.getTelefones() != null && !dto.getTelefones().isEmpty()) {
            existente.setTelefones(validarTelefones(dto.getTelefones()));
        }
        existente.setRua(dto.getRua().trim());
        existente.setNumero(dto.getNumero().trim());
        existente.setBairro(dto.getBairro().trim());
        existente.setCidade(dto.getCidade().trim());
        existente.setUf(ufLimpa);
        existente.setCep(cepValidado);

        return clienteRepository.save(existente);
    }

    @Transactional
    public void eliminar(Long id) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("Validação Java: Cliente não encontrado (ID: " + id + ")."));

        if (pedidoRepository.existsByClienteIdPessoa(id)) {
            throw new RegraNegocioException(
                    "Validação Java: Este cliente possui pedidos/faturas emitidas e não pode ser excluído."
            );
        }

        // Remove vínculo caso este cliente tenha indicado outros clientes
        List<Cliente> indicados = clienteRepository.findByClienteIndicadorIdPessoa(id);
        for (Cliente ind : indicados) {
            ind.setClienteIndicador(null);
            clienteRepository.save(ind);
        }

        clienteRepository.delete(cliente);
    }

    @Transactional
    public Cliente cadastrarComIndicacao(CadastroClienteDTO dto) {
        String cpfLimpo = ValidadorDominio.validarELimparCpf(dto.getCpf());
        ValidadorDominio.validarNomeProprio(dto.getNome(), "Nome Completo");
        ValidadorDominio.validarEmail(dto.getEmail());
        ValidadorDominio.validarTextoObrigatorio(dto.getSenha(), "Palavra-passe", 60);
        ValidadorDominio.validarTextoObrigatorio(dto.getRua(), "Rua", 120);
        ValidadorDominio.validarNumeroEndereco(dto.getNumero());
        ValidadorDominio.validarTextoObrigatorio(dto.getBairro(), "Bairro", 100);
        ValidadorDominio.validarTextoObrigatorio(dto.getCidade(), "Cidade", 100);
        ValidadorDominio.validarTextoObrigatorio(dto.getUf(), "UF", 2);
        String cepValidado = validarCep(dto.getCep());

        if (dto.getSenha().trim().length() < 4) {
            throw new RegraNegocioException("Validação Java: A palavra-passe deve ter pelo menos 4 caracteres.");
        }

        String ufLimpa = dto.getUf().trim().toUpperCase();
        if (!ufLimpa.matches("^[A-Z]{2}$")) {
            throw new RegraNegocioException("Validação Java: A UF deve conter exatamente 2 letras (ex.: PE).");
        }

        if (clienteRepository.findByCpf(cpfLimpo).isPresent()) {
            throw new RegraNegocioException("Validação Java: Já existe um cliente cadastrado com este CPF.");
        }
        if (clienteRepository.findByEmail(dto.getEmail().trim()).isPresent()) {
            throw new RegraNegocioException("Validação Java: Já existe um cliente cadastrado com este e-mail.");
        }

        List<String> telefonesValidados = validarTelefones(dto.getTelefones());

        Cliente novo = new Cliente();
        novo.setCpf(cpfLimpo);
        novo.setNome(dto.getNome().trim());
        novo.setEmail(dto.getEmail().trim());
        novo.setSenha(dto.getSenha().trim());
        novo.setSexo((dto.getSexo() != null && !dto.getSexo().isBlank()) ? dto.getSexo().trim() : "Outro");
        novo.setTelefones(telefonesValidados);

        novo.setRua(dto.getRua().trim());
        novo.setNumero(dto.getNumero().trim());
        novo.setBairro(dto.getBairro().trim());
        novo.setCidade(dto.getCidade().trim());
        novo.setUf(ufLimpa);
        novo.setCep(cepValidado);

        if (dto.getCpfIndicador() != null && !dto.getCpfIndicador().isBlank()) {
            String cpfInd = ValidadorDominio.validarELimparCpf(dto.getCpfIndicador());
            if (cpfInd.equals(cpfLimpo)) {
                throw new RegraNegocioException("Validação Java: Um cliente não pode indicar a si mesmo.");
            }
            Cliente indicador = clienteRepository.findByCpf(cpfInd)
                    .orElseThrow(() -> new RegraNegocioException("Validação Java: Cliente indicador não encontrado com o CPF informado."));
            novo.setClienteIndicador(indicador);
        }

        return clienteRepository.save(novo);
    }

    @Transactional
    public Cliente registrarIndicacao(Long idIndicador, String cpfIndicado) {
        String cpfLimpo = ValidadorDominio.validarELimparCpf(cpfIndicado);

        Cliente indicador = clienteRepository.findById(idIndicador)
                .orElseThrow(() -> new RegraNegocioException("Validação Java: Cliente indicador não encontrado."));

        Cliente indicado = clienteRepository.findByCpf(cpfLimpo)
                .orElseThrow(() -> new RegraNegocioException("Validação Java: Nenhum cliente cadastrado encontrado com o CPF informado."));

        if (indicador.getIdPessoa().equals(indicado.getIdPessoa())) {
            throw new RegraNegocioException("Validação Java: Você não pode indicar a si mesmo.");
        }
        if (indicado.getClienteIndicador() != null) {
            throw new RegraNegocioException("Validação Java: Este cliente já foi indicado anteriormente por outro cliente.");
        }

        indicado.setClienteIndicador(indicador);
        return clienteRepository.save(indicado);
    }

    public List<Cliente> listarIndicadosPor(Long idIndicador) {
        return clienteRepository.findByClienteIndicadorIdPessoa(idIndicador);
    }
}