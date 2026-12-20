package br.com.desafio.entregas.adapter.out;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

interface SpringDataEntregaIdempotenciaRepository extends JpaRepository<EntregaIdempotencia, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<EntregaIdempotencia> findByClienteAndChave(String cliente, String chave);
}
