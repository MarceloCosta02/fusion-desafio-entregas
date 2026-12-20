package br.com.desafio.entregas.application;

import br.com.desafio.entregas.domain.Entrega;
import br.com.desafio.entregas.domain.EntregaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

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
    public int totalVolumesDeTodos() {
        int x = 0;
        for (Entrega entidade : repo.listarTodosComVolumes()) {
            x += entidade.getVolumes().size();
        }
        return x;
    }
}
