package br.com.desafio.entregas.adapter.out;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntregaIdempotenciaRepositoryAdapterTest {
    @Test
    void chaveValeAteExatamenteVinteEQuatroHoras() {
        Instant criadaEm = Instant.parse("2026-01-01T00:00:00Z");
        Instant limite = criadaEm.plus(24, ChronoUnit.HOURS);

        assertTrue(EntregaIdempotenciaRepositoryAdapter.dentroDaJanela(criadaEm, limite));
        assertFalse(EntregaIdempotenciaRepositoryAdapter.dentroDaJanela(criadaEm, limite.plusNanos(1)));
    }
}
