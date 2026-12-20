package br.com.desafio.entregas.adapter.out;

import br.com.desafio.entregas.domain.Entrega;
import br.com.desafio.entregas.domain.EntregaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public class EntregaRepositoryAdapter implements EntregaRepository {

    private final SpringDataEntregaRepository jpa;

    public EntregaRepositoryAdapter(SpringDataEntregaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Entrega> buscarPorId(Long id) {
        return jpa.findById(id);
    }

    @Override
    public List<Entrega> listarTodosComVolumes() {
        return jpa.listarTodosComVolumes();
    }

    @Override
    public Entrega salvar(Entrega entidade) {
        return jpa.save(entidade);
    }
}
