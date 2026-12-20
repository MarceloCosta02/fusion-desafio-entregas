package br.com.desafio.entregas.application;

import br.com.desafio.entregas.domain.Entrega;
import br.com.desafio.entregas.domain.EntregaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;

@Service
public class CriarEntregaService {

    private final EntregaRepository repo;

    public CriarEntregaService(EntregaRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public Entrega executar(String cliente, List<String> volumes, BigDecimal total) {
        return repo.salvar(new Entrega(cliente, volumes, total));
    }
}
