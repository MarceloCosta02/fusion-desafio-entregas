package br.com.desafio.entregas.adapter.out;

import br.com.desafio.entregas.domain.Entrega;
import br.com.desafio.entregas.domain.EntregaRepository;
import org.hibernate.Hibernate;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    public Optional<Entrega> buscarPorIdParaAtualizacao(Long id) {
        return jpa.buscarPorIdParaAtualizacao(id).map(entrega -> {
            Hibernate.initialize(entrega.getVolumes());
            return entrega;
        });
    }

    @Override
    public List<Entrega> listarTodosComVolumes() {
        return entregasUnicas(jpa.listarTodosComVolumes());
    }

    @Override
    public List<Entrega> listarPaginaComVolumes(int pagina, int tamanho) {
        List<Long> ids = jpa.listarIds(PageRequest.of(pagina, tamanho));
        if (ids.isEmpty()) {
            return List.of();
        }
        return entregasUnicas(jpa.listarPorIdsComVolumes(ids));
    }

    private List<Entrega> entregasUnicas(List<Entrega> entregas) {
        Map<Long, Entrega> porId = new LinkedHashMap<>();
        for (Entrega entrega : entregas) {
            porId.putIfAbsent(entrega.getId(), entrega);
        }
        return List.copyOf(porId.values());
    }

    @Override
    public Entrega salvar(Entrega entidade) {
        return jpa.save(entidade);
    }
}
