package com.livraria.Controller;

import com.livraria.DTO.CadastroClienteDTO;
import com.livraria.Model.Cliente;
import com.livraria.Service.ClienteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/clientes")
@CrossOrigin(origins = "*")
public class ClienteController {

    @Autowired
    private ClienteService clienteService;

    @GetMapping
    public List<Cliente> listarTodos() {
        return clienteService.listarTodos();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Cliente> buscarPorId(@PathVariable Long id) {
        return clienteService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/cpf/{cpf}")
    public ResponseEntity<Cliente> buscarPorCpf(@PathVariable String cpf) {
        return clienteService.buscarPorCpf(cpf)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Cliente> cadastrarCliente(@RequestBody CadastroClienteDTO dto) {
        return ResponseEntity.ok(clienteService.cadastrarComIndicacao(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Cliente> atualizarCliente(@PathVariable Long id, @RequestBody CadastroClienteDTO dto) {
        return ResponseEntity.ok(clienteService.atualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> excluirCliente(@PathVariable Long id) {
        clienteService.eliminar(id);
        return ResponseEntity.ok("Cliente excluído com sucesso.");
    }

    @PostMapping("/{id}/indicar")
    public ResponseEntity<?> indicarCliente(
            @PathVariable Long id,
            @RequestBody Map<String, String> payload) {
        String cpfIndicado = (payload != null) ? payload.get("cpfIndicado") : null;
        Cliente indicado = clienteService.registrarIndicacao(id, cpfIndicado);
        return ResponseEntity.ok(Map.of(
                "sucesso", true,
                "mensagem", "Indicação registada com sucesso para " + indicado.getNome() + "!"
        ));
    }

    @GetMapping("/{id}/indicados")
    public ResponseEntity<List<Cliente>> listarIndicados(@PathVariable Long id) {
        return ResponseEntity.ok(clienteService.listarIndicadosPor(id));
    }
}