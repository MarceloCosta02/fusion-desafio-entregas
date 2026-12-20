package br.com.desafio.entregas;

import br.com.desafio.entregas.domain.Entrega;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:listagem;DB_CLOSE_DELAY=-1",
        "spring.jpa.open-in-view=false",
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
@AutoConfigureMockMvc
@Transactional
class ListagemEntregaTest {

    @Autowired private MockMvc mvc;
    @Autowired private EntityManager entityManager;
    @Autowired private EntityManagerFactory entityManagerFactory;
    @Autowired private ObjectMapper objectMapper;

    private final List<Long> ids = new ArrayList<>();
    private Statistics statistics;

    @BeforeEach
    void prepararEntregas() {
        for (int i = 0; i < 105; i++) {
            List<String> volumes = i == 0 ? List.of("a", "a", "b")
                    : i == 1 ? List.of() : List.of("x", "y");
            Entrega entrega = new Entrega("Cliente " + i, volumes, BigDecimal.TEN);
            entityManager.persist(entrega);
            ids.add(entrega.getId());
        }
        entityManager.flush();
        entityManager.clear();
        statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
    }

    @Test
    void paginaPorEntregaSemDuplicarOuPerderVolumesEComConsultasLimitadas() throws Exception {
        JsonNode primeira = listar("?page=0&size=2");
        assertThat(primeira).hasSize(2);
        assertThat(primeira.get(0).get("id").asLong()).isEqualTo(ids.get(0));
        assertThat(primeira.get(0).get("volumes")).hasSize(3);
        List<String> volumes = new ArrayList<>();
        primeira.get(0).get("volumes").forEach(volume -> volumes.add(volume.asText()));
        assertThat(volumes).containsExactlyInAnyOrder("a", "a", "b");
        assertThat(primeira.get(1).get("id").asLong()).isEqualTo(ids.get(1));
        assertThat(primeira.get(1).get("volumes")).isEmpty();
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(2);
        assertThat(statistics.getEntityLoadCount()).isEqualTo(2);
        assertThat(statistics.getQueryStatistics("select p.id from Entrega p order by p.id")
                .getExecutionRowCount()).isEqualTo(2);

        entityManager.clear();
        statistics.clear();
        JsonNode ultima = listar("?page=10&size=10");
        assertThat(ultima).hasSize(5);
        assertThat(ultima.get(0).get("id").asLong()).isEqualTo(ids.get(100));
        assertThat(ultima.get(4).get("id").asLong()).isEqualTo(ids.get(104));
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(2);

        entityManager.clear();
        statistics.clear();
        assertThat(listar("?page=11&size=10")).isEmpty();
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void aplicaPadroesQuandoUmParametroEstaAusente() throws Exception {
        assertThat(listar("?page=1")).hasSize(50);
        entityManager.clear();
        statistics.clear();
        JsonNode primeira = listar("?size=3");
        assertThat(primeira).hasSize(3);
        assertThat(primeira.get(0).get("id").asLong()).isEqualTo(ids.get(0));
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void semParametrosMantemListagemCompletaSemDuplicatas() throws Exception {
        JsonNode resposta = listar("");
        assertThat(resposta).hasSize(105);
        assertThat(resposta.get(0).get("volumes")).hasSize(3);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void rejeitaPaginacaoInvalida() throws Exception {
        for (String query : List.of("?page=-1", "?page=", "?size=", "?size=0", "?size=101",
                "?page=2147483647&size=2", "?page=abc")) {
            mvc.perform(get("/entregas" + query)).andExpect(status().isBadRequest());
        }
    }

    private JsonNode listar(String query) throws Exception {
        String resposta = mvc.perform(get("/entregas" + query))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resposta);
    }
}
