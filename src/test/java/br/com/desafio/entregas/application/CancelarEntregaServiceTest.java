package br.com.desafio.entregas.application;

import br.com.desafio.entregas.domain.Entrega;
import br.com.desafio.entregas.domain.EntregaRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CancelarEntregaServiceTest {

    private final EntregaRepository repo = mock(EntregaRepository.class);
    private final CancelarEntregaService service = new CancelarEntregaService(repo);

    @Test
    void cancelaEntregaExistente() {
        Entrega entrega = new Entrega("Ana", List.of("volume"), BigDecimal.TEN);
        when(repo.buscarPorIdParaAtualizacao(1L)).thenReturn(Optional.of(entrega));
        when(repo.salvar(entrega)).thenReturn(entrega);

        Entrega resultado = service.executar(1L);

        assertSame(entrega, resultado);
        assertEquals(Entrega.Status.CANCELADO, resultado.getStatus());
        assertEquals(1, resultado.getEstornos());
        verify(repo).salvar(entrega);
    }

    @Test
    void falhaQuandoEntregaNaoExiste() {
        when(repo.buscarPorIdParaAtualizacao(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.executar(1L));

        verify(repo, never()).salvar(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void falhaQuandoEntregaJaFoiConcluida() {
        Entrega entrega = mock(Entrega.class);
        when(repo.buscarPorIdParaAtualizacao(1L)).thenReturn(Optional.of(entrega));
        when(entrega.getStatus()).thenReturn(Entrega.Status.ENTREGUE);

        assertThrows(IllegalStateException.class, () -> service.executar(1L));

        verify(entrega, never()).cancelar();
        verify(repo, never()).salvar(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void naoEstornaNovamenteEntregaJaCancelada() {
        Entrega entrega = new Entrega("Ana", List.of("volume"), BigDecimal.TEN);
        entrega.cancelar();
        when(repo.buscarPorIdParaAtualizacao(1L)).thenReturn(Optional.of(entrega));

        assertSame(entrega, service.executar(1L));
        assertEquals(1, entrega.getEstornos());
        verify(repo, never()).salvar(org.mockito.ArgumentMatchers.any());
    }
}
