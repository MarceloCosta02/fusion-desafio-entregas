package br.com.desafio.entregas;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.handler;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.jpa.open-in-view=false")
@AutoConfigureMockMvc
class EntregaApplicationTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void contextoSobe() {
    }

    @Test
    void criaEAprova() throws Exception {
        String corpo = "{\"cliente\":\"Ana\",\"volumes\":[\"a\"],\"total\":100.00}";
        String resposta = mvc.perform(post("/entregas")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CRIADO"))
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(resposta.replaceAll(".*\"id\":(\\d+).*", "$1"));
        mvc.perform(post("/entregas/" + id + "/aprovar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROVADO"));
    }

    @Test
    void aprovarInexistenteRetorna404() throws Exception {
        mvc.perform(post("/entregas/999999/aprovar"))
                .andExpect(status().isNotFound());
    }

    @Test
    void buscaEntregaPorIdComVolumes() throws Exception {
        String corpo = "{\"cliente\":\"Ana\",\"volumes\":[\"a\",\"b\"],\"total\":100.00}";
        String resposta = mvc.perform(post("/entregas")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(resposta.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mvc.perform(get("/entregas/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.cliente").value("Ana"))
                .andExpect(jsonPath("$.status").value("CRIADO"))
                .andExpect(jsonPath("$.volumes[0]").value("a"))
                .andExpect(jsonPath("$.volumes[1]").value("b"))
                .andExpect(jsonPath("$.volumes.length()").value(2))
                .andExpect(jsonPath("$.total").value(100.00))
                .andExpect(jsonPath("$.estornos").value(0));
    }

    @Test
    void buscarInexistenteRetorna404() throws Exception {
        mvc.perform(get("/entregas/999999"))
                .andExpect(status().isNotFound())
                .andExpect(handler().methodName("buscarPorId"))
                .andExpect(content().string(""));
    }
}
