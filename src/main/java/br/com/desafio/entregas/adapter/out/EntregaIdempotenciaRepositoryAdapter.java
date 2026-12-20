package br.com.desafio.entregas.adapter.out;

import br.com.desafio.entregas.domain.Entrega;
import br.com.desafio.entregas.domain.EntregaIdempotenciaRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Repository
class EntregaIdempotenciaRepositoryAdapter implements EntregaIdempotenciaRepository {
    private final SpringDataEntregaIdempotenciaRepository chaves;
    private final SpringDataEntregaRepository entregas;
    private final TransactionTemplate transacao;

    EntregaIdempotenciaRepositoryAdapter(SpringDataEntregaIdempotenciaRepository chaves,
            SpringDataEntregaRepository entregas, PlatformTransactionManager gerenciador) {
        this.chaves = chaves;
        this.entregas = entregas;
        this.transacao = new TransactionTemplate(gerenciador);
        this.transacao.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public Entrega criarOuBuscar(String cliente, String chave, List<String> volumes, BigDecimal total) {
        try {
            return transacao.execute(status -> criarOuBuscarNaTransacao(cliente, chave, volumes, total, false)
                    .orElseThrow());
        } catch (DataIntegrityViolationException ex) {
            if (!conflitoDeChave(ex)) {
                throw ex;
            }
            // Uma inserção concorrente pode ter vencido a restrição única; a primeira transação já foi desfeita.
            return transacao.execute(status -> criarOuBuscarNaTransacao(cliente, chave, volumes, total, true)
                    .orElseThrow(() -> ex));
        }
    }

    private Optional<Entrega> criarOuBuscarNaTransacao(String cliente, String chave,
            List<String> volumes, BigDecimal total, boolean somenteExistente) {
        Optional<EntregaIdempotencia> registro = chaves.findByClienteAndChave(cliente, chave);
        Instant agora = Instant.now();
        if (registro.isPresent() && dentroDaJanela(registro.get().getCriadaEm(), agora)) {
            Entrega existente = registro.get().getEntrega();
            existente.getVolumes().size();
            return Optional.of(existente);
        }
        if (somenteExistente && registro.isEmpty()) {
            return Optional.empty();
        }
        Entrega nova = entregas.save(new Entrega(cliente, volumes, total));
        if (registro.isPresent()) {
            registro.get().atualizar(agora, nova);
        } else {
            chaves.saveAndFlush(new EntregaIdempotencia(cliente, chave, agora, nova));
        }
        return Optional.of(nova);
    }

    static boolean dentroDaJanela(Instant criadaEm, Instant agora) {
        return !agora.isAfter(criadaEm.plus(Duration.ofHours(24)));
    }

    private boolean conflitoDeChave(DataIntegrityViolationException ex) {
        for (Throwable causa = ex; causa != null; causa = causa.getCause()) {
            if (causa instanceof ConstraintViolationException violacao
                    && violacao.getConstraintName() != null
                    && violacao.getConstraintName().toUpperCase(Locale.ROOT)
                    .contains("UK_ENTREGA_IDEMPOTENCIA_CLIENTE_CHAVE")) {
                return true;
            }
        }
        return false;
    }
}
