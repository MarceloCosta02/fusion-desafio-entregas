package br.com.desafio.entregas.domain;

import java.util.List;
import java.util.Optional;

public interface EntregaRepository {
    Optional<Entrega> buscarPorId(Long id);
    List<Entrega> listarTodosComVolumes();
    Entrega salvar(Entrega entidade);
}
