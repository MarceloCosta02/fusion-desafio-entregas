package br.com.desafio.entregas.domain;

import java.math.BigDecimal;
import java.util.List;

public interface EntregaIdempotenciaRepository {
    Entrega criarOuBuscar(String cliente, String chave, List<String> volumes, BigDecimal total);
}
