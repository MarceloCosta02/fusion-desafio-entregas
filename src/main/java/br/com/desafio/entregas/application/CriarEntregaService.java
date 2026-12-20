package br.com.desafio.entregas.application;

import br.com.desafio.entregas.domain.Entrega;
import br.com.desafio.entregas.domain.EntregaRepository;
import br.com.desafio.entregas.domain.EntregaIdempotenciaRepository;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.List;

@Service
public class CriarEntregaService {

    private final EntregaRepository repo;
    private final EntregaIdempotenciaRepository idempotencia;

    public CriarEntregaService(EntregaRepository repo, EntregaIdempotenciaRepository idempotencia) {
        this.repo = repo;
        this.idempotencia = idempotencia;
    }

    public Entrega executar(String cliente, List<String> volumes, BigDecimal total, String chave) {
        if (chave == null) {
            return repo.salvar(new Entrega(cliente, volumes, total));
        }
        return idempotencia.criarOuBuscar(cliente, chave, volumes, total);
    }
}
