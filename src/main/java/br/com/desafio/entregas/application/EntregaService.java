package br.com.desafio.entregas.application;

import br.com.desafio.entregas.domain.Entrega;
import br.com.desafio.entregas.domain.EntregaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
public class EntregaService {

    private final EntregaRepository repo;

    public EntregaService(EntregaRepository repo) {
        this.repo = repo;
    }

    @Transactional(readOnly = true)
    public List<Entrega> listarComVolumes() {
        return repo.listarTodosComVolumes();
    }

    @Transactional(readOnly = true)
    public List<Entrega> listarPaginaComVolumes(int pagina, int tamanho) {
        return repo.listarPaginaComVolumes(pagina, tamanho);
    }

    @Transactional(readOnly = true)
    public Optional<Entrega> buscarPorId(Long id) {
        return repo.buscarPorId(id);
    }

    @Transactional(readOnly = true)
    public int totalVolumesDeTodos() {
        int totalVolumes = 0;
        for (Entrega entidade : repo.listarTodosComVolumes()) {
            totalVolumes += entidade.getVolumes().size();
        }
        return totalVolumes;
    }
}
