package br.com.desafio.entregas.adapter.out;

import br.com.desafio.entregas.domain.Entrega;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

interface SpringDataEntregaRepository extends JpaRepository<Entrega, Long> {

    @Query("select p from Entrega p left join fetch p.volumes")
    List<Entrega> listarTodosComVolumes();
}
