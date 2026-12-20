package br.com.desafio.entregas.adapter.in;

import br.com.desafio.entregas.application.AprovarEntregaService;
import br.com.desafio.entregas.application.CriarEntregaService;
import br.com.desafio.entregas.application.EntregaService;
import br.com.desafio.entregas.domain.Entrega;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/entregas")
public class EntregaController {

    public record CriarEntregaRequest(String cliente, List<String> volumes, BigDecimal total) {}

    public record EntregaResponse(Long id, String cliente, String status,
                               List<String> volumes, BigDecimal total, int estornos) {
        static EntregaResponse de(Entrega entidade) {
            return new EntregaResponse(entidade.getId(), entidade.getCliente(),
                    entidade.getStatus().name(), entidade.getVolumes(),
                    entidade.getTotal(), entidade.getEstornos());
        }
    }

    private final CriarEntregaService criar;
    private final AprovarEntregaService aprovar;
    private final EntregaService consulta;

    public EntregaController(CriarEntregaService criar, AprovarEntregaService aprovar, EntregaService consulta) {
        this.criar = criar;
        this.aprovar = aprovar;
        this.consulta = consulta;
    }

    @PostMapping
    public ResponseEntity<EntregaResponse> criar(@RequestBody CriarEntregaRequest request) {
        Entrega criado = criar.executar(request.cliente(), request.volumes(), request.total());
        return ResponseEntity.status(HttpStatus.CREATED).body(EntregaResponse.de(criado));
    }

    @GetMapping
    public List<EntregaResponse> listar() {
        return consulta.listarComVolumes().stream().map(EntregaResponse::de).toList();
    }

    @PostMapping("/{id}/aprovar")
    public ResponseEntity<EntregaResponse> aprovar(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(EntregaResponse.de(aprovar.executar(id)));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.notFound().build();
        }
    }
}
