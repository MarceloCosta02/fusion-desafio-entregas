package br.com.desafio.entregas.domain;

import java.util.List;
import java.util.Optional;

public interface EntregaRepository {
    Optional<Entrega> buscarPorId(Long id);
    Optional<Entrega> buscarPorIdParaAtualizacao(Long id);
    List<Entrega> listarTodosComVolumes();
    List<Entrega> listarPaginaComVolumes(int pagina, int tamanho);
    Entrega salvar(Entrega entidade);
}
