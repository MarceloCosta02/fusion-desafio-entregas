package br.com.desafio.entregas.application;

import br.com.desafio.entregas.domain.Entrega;
import br.com.desafio.entregas.domain.EntregaRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:cancelamento;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
        "spring.jpa.open-in-view=false"
})
class CancelarEntregaConcorrenciaTest {

    @Autowired private CancelarEntregaService cancelar;
    @MockitoSpyBean private EntregaRepository repo;

    @Test
    void serializaSomenteCancelamentosDaMesmaEntrega() throws Exception {
        Long id = repo.salvar(new Entrega("Ana", List.of("a"), BigDecimal.TEN)).getId();
        Long outroId = repo.salvar(new Entrega("Bia", List.of("b"), BigDecimal.TEN)).getId();
        clearInvocations(repo);

        CountDownLatch primeiraNoEstorno = new CountDownLatch(1);
        CountDownLatch liberarPrimeira = new CountDownLatch(1);
        CountDownLatch segundaNaBusca = new CountDownLatch(1);
        AtomicReference<Thread> threadSegunda = new AtomicReference<>();
        AtomicBoolean primeira = new AtomicBoolean(true);
        doAnswer(invocacao -> {
            if (Thread.currentThread() == threadSegunda.get()) {
                segundaNaBusca.countDown();
            }
            return invocacao.callRealMethod();
        }).when(repo).buscarPorIdParaAtualizacao(id);
        doAnswer(invocacao -> {
            Entrega entrega = invocacao.getArgument(0);
            if (id.equals(entrega.getId()) && primeira.compareAndSet(true, false)) {
                primeiraNoEstorno.countDown();
                if (!liberarPrimeira.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Tempo esgotado aguardando liberação");
                }
            }
            return invocacao.callRealMethod();
        }).when(repo).salvar(any(Entrega.class));

        ExecutorService executor = Executors.newFixedThreadPool(3);
        try {
            Future<Entrega> resultadoPrimeiro = executor.submit(() -> cancelar.executar(id));
            assertTrue(primeiraNoEstorno.await(10, TimeUnit.SECONDS));

            Future<Entrega> resultadoSegundo = executor.submit(() -> {
                threadSegunda.set(Thread.currentThread());
                return cancelar.executar(id);
            });
            assertTrue(segundaNaBusca.await(10, TimeUnit.SECONDS));
            assertThrows(TimeoutException.class, () -> resultadoSegundo.get(500, TimeUnit.MILLISECONDS),
                    "O segundo cancelamento não aguardou a transação da mesma entrega");

            Future<Entrega> resultadoOutro = executor.submit(() -> cancelar.executar(outroId));
            assertEquals(1, resultadoOutro.get(5, TimeUnit.SECONDS).getEstornos());

            liberarPrimeira.countDown();
            Entrega primeiraEntrega = resultadoPrimeiro.get(10, TimeUnit.SECONDS);
            Entrega segundaEntrega = resultadoSegundo.get(10, TimeUnit.SECONDS);
            assertEquals(Entrega.Status.CANCELADO, primeiraEntrega.getStatus());
            assertEquals(1, primeiraEntrega.getEstornos());
            assertEquals(Entrega.Status.CANCELADO, segundaEntrega.getStatus());
            assertEquals(1, segundaEntrega.getEstornos());
            assertEquals(List.of("a"), segundaEntrega.getVolumes());
            assertEquals(1, repo.buscarPorId(id).orElseThrow().getEstornos());
            verify(repo, times(2)).salvar(any(Entrega.class));
        } finally {
            liberarPrimeira.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        }
    }
}
