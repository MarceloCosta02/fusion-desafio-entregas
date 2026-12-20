package br.com.desafio.entregas.adapter.out;

import br.com.desafio.entregas.domain.Entrega;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "entrega_idempotencia", uniqueConstraints =
        @UniqueConstraint(name = "uk_entrega_idempotencia_cliente_chave", columnNames = {"cliente", "chave"}))
class EntregaIdempotencia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String cliente;

    @Column(nullable = false)
    private String chave;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    @ManyToOne(optional = false)
    @JoinColumn(name = "entrega_id", nullable = false)
    private Entrega entrega;

    protected EntregaIdempotencia() {}

    EntregaIdempotencia(String cliente, String chave, Instant criadaEm, Entrega entrega) {
        this.cliente = cliente;
        this.chave = chave;
        atualizar(criadaEm, entrega);
    }

    void atualizar(Instant criadaEm, Entrega entrega) {
        this.criadaEm = criadaEm;
        this.entrega = entrega;
    }

    Instant getCriadaEm() { return criadaEm; }
    Entrega getEntrega() { return entrega; }
}
