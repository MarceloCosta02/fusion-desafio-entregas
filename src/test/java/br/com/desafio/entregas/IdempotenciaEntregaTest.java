package br.com.desafio.entregas;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import br.com.desafio.entregas.application.CriarEntregaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.jpa.open-in-view=false")
@AutoConfigureMockMvc
class IdempotenciaEntregaTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private CriarEntregaService criarEntrega;

    private JsonNode criar(String cliente, String chave, String volume) throws Exception {
        String corpo = json.writeValueAsString(
                new EntregaRequest(cliente, List.of(volume), new BigDecimal("100.00")));
        var pedido = post("/entregas").contentType(MediaType.APPLICATION_JSON).content(corpo);
        if (chave != null) {
            pedido.header("Idempotency-Key", chave);
        }
        return json.readTree(mvc.perform(pedido).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    private record EntregaRequest(String cliente, List<String> volumes, BigDecimal total) {}

    @Test
    void retornaEntregaExistenteDoMesmoClienteMesmoComCorpoDiferente() throws Exception {
        String cliente = UUID.randomUUID().toString();
        JsonNode primeira = criar(cliente, "pedido-1", "original");
        JsonNode repetida = criar(cliente, "pedido-1", "diferente");

        assertEquals(primeira, repetida);
        assertEquals(1, quantidade(cliente));
    }

    @Test
    void retornaEstadoAtualDaEntregaExistente() throws Exception {
        String cliente = UUID.randomUUID().toString();
        long id = criar(cliente, "chave", "a").get("id").asLong();
        mvc.perform(post("/entregas/" + id + "/aprovar")).andExpect(status().isOk());

        JsonNode repetida = criar(cliente, "chave", "ignorado");
        assertEquals(id, repetida.get("id").asLong());
        assertEquals("APROVADO", repetida.get("status").asText());
        assertEquals(1, quantidade(cliente));
    }

    @Test
    void isolaClientesEChavesESemChaveContinuaCriando() throws Exception {
        String cliente = UUID.randomUUID().toString();
        String outroCliente = UUID.randomUUID().toString();
        long id = criar(cliente, "chave-1", "a").get("id").asLong();

        assertNotEquals(id, criar(outroCliente, "chave-1", "a").get("id").asLong());
        assertNotEquals(id, criar(cliente, "chave-2", "a").get("id").asLong());
        assertNotEquals(criar(cliente, null, "a").get("id").asLong(),
                criar(cliente, null, "a").get("id").asLong());
        assertEquals(4, quantidade(cliente));
        assertEquals(1, quantidade(outroCliente));
    }

    @Test
    void expiraAposVinteEQuatroHorasSemAlterarAEntregaAnterior() throws Exception {
        String cliente = UUID.randomUUID().toString();
        long original = criar(cliente, "chave-expira", "original").get("id").asLong();
        alterarData(cliente, Instant.now().minus(23, ChronoUnit.HOURS));
        assertEquals(original, criar(cliente, "chave-expira", "ainda-valida").get("id").asLong());

        alterarData(cliente, Instant.now().minus(25, ChronoUnit.HOURS));
        JsonNode nova = criar(cliente, "chave-expira", "nova");
        assertNotEquals(original, nova.get("id").asLong());
        assertEquals("nova", nova.get("volumes").get(0).asText());
        assertEquals(nova, criar(cliente, "chave-expira", "ignorada"));
        assertEquals(2, quantidade(cliente));
    }

    @Test
    void requisicoesSimultaneasCriamUmaUnicaEntrega() throws Exception {
        String cliente = UUID.randomUUID().toString();
        JsonNode primeira = criarSimultaneamente(cliente);
        assertEquals(1, quantidade(cliente));

        alterarData(cliente, Instant.now().minus(25, ChronoUnit.HOURS));
        JsonNode nova = criarSimultaneamente(cliente);
        assertNotEquals(primeira.get("id"), nova.get("id"));
        assertEquals(2, quantidade(cliente));
    }

    private JsonNode criarSimultaneamente(String cliente) throws Exception {
        int numeroDeRequisicoes = 8;
        ExecutorService executor = Executors.newFixedThreadPool(numeroDeRequisicoes);
        CountDownLatch prontas = new CountDownLatch(numeroDeRequisicoes);
        CountDownLatch iniciar = new CountDownLatch(1);
        try {
            List<Future<JsonNode>> respostas = new ArrayList<>();
            for (int i = 0; i < numeroDeRequisicoes; i++) {
                respostas.add(executor.submit(() -> {
                    prontas.countDown();
                    if (!iniciar.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Tempo esgotado aguardando início");
                    }
                    return criar(cliente, "simultanea", "a");
                }));
            }
            if (!prontas.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Tempo esgotado aguardando requisições");
            }
            iniciar.countDown();
            JsonNode primeira = respostas.get(0).get(30, TimeUnit.SECONDS);
            for (Future<JsonNode> resposta : respostas) {
                assertEquals(primeira, resposta.get(30, TimeUnit.SECONDS));
            }
            return primeira;
        } finally {
            iniciar.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void rejeitaChaveVaziaOuClienteAusenteQuandoHaChave() throws Exception {
        String corpo = "{\"cliente\":\"Ana\",\"volumes\":[\"a\"],\"total\":100}";
        mvc.perform(post("/entregas").contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", " ").content(corpo))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/entregas").contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "x".repeat(256)).content(corpo))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/entregas").contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "chave")
                        .content("{\"volumes\":[\"a\"],\"total\":100}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void falhaNaPersistenciaNaoReservaChaveNemCriaEntrega() throws Exception {
        String cliente = UUID.randomUUID().toString();
        assertThrows(DataIntegrityViolationException.class, () -> criarEntrega.executar(
                cliente, List.of("x".repeat(256)), BigDecimal.TEN, "chave"));
        assertEquals(0, quantidade(cliente));
        assertEquals(0, jdbc.queryForObject(
                "select count(*) from entrega_idempotencia where cliente = ?", Integer.class, cliente));
        assertEquals("valido", criar(cliente, "chave", "valido").get("volumes").get(0).asText());
        assertEquals(1, quantidade(cliente));
    }

    private void alterarData(String cliente, Instant data) {
        assertEquals(1, jdbc.update("update entrega_idempotencia set criada_em = ? where cliente = ?",
                java.sql.Timestamp.from(data), cliente));
    }

    private int quantidade(String cliente) {
        return jdbc.queryForObject("select count(*) from entrega where cliente = ?", Integer.class, cliente);
    }
}
