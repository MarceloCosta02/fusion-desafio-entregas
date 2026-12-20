package br.com.desafio.entregas.application;

import br.com.desafio.entregas.domain.Entrega;
import br.com.desafio.entregas.domain.EntregaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AprovarEntregaService {

    private final EntregaRepository repo;

    public AprovarEntregaService(EntregaRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public Entrega executar(Long id) {
        Entrega entidade = repo.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("entrega nao encontrado"));
        entidade.aprovar();
        return repo.salvar(entidade);
    }
}
