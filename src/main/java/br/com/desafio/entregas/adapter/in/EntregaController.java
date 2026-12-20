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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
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
    public ResponseEntity<EntregaResponse> criar(@RequestBody CriarEntregaRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String chave) {
        if (chave != null && (chave.isBlank() || chave.length() > 255
                || request.cliente() == null || request.cliente().isBlank()
                || request.cliente().length() > 255)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chave ou cliente inválido");
        }
        Entrega criado = criar.executar(request.cliente(), request.volumes(), request.total(), chave);
        return ResponseEntity.status(HttpStatus.CREATED).body(EntregaResponse.de(criado));
    }

    @GetMapping
    public List<EntregaResponse> listar(@RequestParam(value = "page", required = false) String pagina,
                                        @RequestParam(value = "size", required = false) String tamanho) {
        List<Entrega> entregas;
        if (pagina == null && tamanho == null) {
            entregas = consulta.listarComVolumes();
        } else {
            int paginaAtual;
            int tamanhoPagina;
            try {
                paginaAtual = pagina == null ? 0 : Integer.parseInt(pagina);
                tamanhoPagina = tamanho == null ? 50 : Integer.parseInt(tamanho);
            } catch (NumberFormatException ex) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Paginação inválida", ex);
            }
            if (paginaAtual < 0 || tamanhoPagina < 1 || tamanhoPagina > 100
                    || (long) paginaAtual * tamanhoPagina > Integer.MAX_VALUE) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Paginação inválida");
            }
            entregas = consulta.listarPaginaComVolumes(paginaAtual, tamanhoPagina);
        }
        return entregas.stream().map(EntregaResponse::de).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<EntregaResponse> buscarPorId(@PathVariable Long id) {
        return consulta.buscarPorId(id)
                .map(EntregaResponse::de)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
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
