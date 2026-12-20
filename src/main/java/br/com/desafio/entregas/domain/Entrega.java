package br.com.desafio.entregas.domain;

import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Entrega {

    public enum Status { CRIADO, APROVADO, CANCELADO, ENTREGUE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String cliente;

    @Enumerated(EnumType.STRING)
    private Status status;

    @ElementCollection(fetch = FetchType.LAZY)
    private List<String> volumes = new ArrayList<>();

    private BigDecimal total;
    private int estornos;

    protected Entrega() {
    }

    public Entrega(String cliente, List<String> volumes, BigDecimal total) {
        this.cliente = cliente;
        this.volumes = new ArrayList<>(volumes);
        this.total = total;
        this.status = Status.CRIADO;
    }

    public void aprovar() {
        this.status = Status.APROVADO;
    }

    public void cancelar() {
        this.status = Status.CANCELADO;
        this.estornos++;
    }

    public Long getId() { return id; }
    public String getCliente() { return cliente; }
    public Status getStatus() { return status; }
    public List<String> getVolumes() { return volumes; }
    public BigDecimal getTotal() { return total; }
    public int getEstornos() { return estornos; }
}
