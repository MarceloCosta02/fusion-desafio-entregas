package br.com.desafio.entregas.adapter.out;

import br.com.desafio.entregas.domain.Entrega;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EntregaRepositoryAdapterTest {

    @Test
    void removeEntregasRepetidasPeloJoinSemModificarVolumes() {
        SpringDataEntregaRepository jpa = mock(SpringDataEntregaRepository.class);
        Entrega primeira = mock(Entrega.class);
        Entrega segunda = mock(Entrega.class);
        when(primeira.getId()).thenReturn(1L);
        when(segunda.getId()).thenReturn(2L);
        when(primeira.getVolumes()).thenReturn(List.of("a", "a", "b"));
        when(jpa.listarTodosComVolumes()).thenReturn(List.of(primeira, primeira, segunda));
        when(jpa.listarIds(PageRequest.of(0, 2))).thenReturn(List.of(1L, 2L));
        when(jpa.listarPorIdsComVolumes(List.of(1L, 2L))).thenReturn(List.of(primeira, primeira, segunda));

        EntregaRepositoryAdapter adapter = new EntregaRepositoryAdapter(jpa);
        assertThat(adapter.listarTodosComVolumes()).containsExactly(primeira, segunda);
        assertThat(adapter.listarPaginaComVolumes(0, 2)).containsExactly(primeira, segunda);
        assertThat(primeira.getVolumes()).containsExactly("a", "a", "b");
    }
}
