package br.com.desafio.entregas.application;

import br.com.desafio.entregas.domain.Entrega;
import br.com.desafio.entregas.domain.EntregaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CancelarEntregaService {

    private final EntregaRepository repo;

    public CancelarEntregaService(EntregaRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public Entrega executar(Long id) {
        Entrega entidade = repo.buscarPorIdParaAtualizacao(id)
                .orElseThrow(() -> new IllegalArgumentException("entrega nao encontrado"));
        if (entidade.getStatus() == Entrega.Status.ENTREGUE) {
            throw new IllegalStateException("entrega ja concluida");
        }
        if (entidade.getStatus() == Entrega.Status.CANCELADO) {
            return entidade;
        }
        entidade.cancelar();
        return repo.salvar(entidade);
    }
}
