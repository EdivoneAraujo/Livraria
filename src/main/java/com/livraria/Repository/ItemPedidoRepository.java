package com.livraria.Repository;

import com.livraria.Model.ItemPedido;
import com.livraria.Model.ItemPedidoId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ItemPedidoRepository extends JpaRepository<ItemPedido, ItemPedidoId> {
    boolean existsByLivroIdLivro(Long idLivro);
}