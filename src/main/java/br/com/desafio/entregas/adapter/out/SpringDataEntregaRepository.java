package br.com.desafio.entregas.adapter.out;

import br.com.desafio.entregas.domain.Entrega;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

interface SpringDataEntregaRepository extends JpaRepository<Entrega, Long> {

    @Override
    @EntityGraph(attributePaths = "volumes")
    Optional<Entrega> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Entrega p where p.id = :id")
    Optional<Entrega> buscarPorIdParaAtualizacao(@Param("id") Long id);

    @Query("select p from Entrega p left join fetch p.volumes")
    List<Entrega> listarTodosComVolumes();

    @Query("select p.id from Entrega p order by p.id")
    List<Long> listarIds(Pageable pageable);

    @Query("select p from Entrega p left join fetch p.volumes where p.id in :ids order by p.id")
    List<Entrega> listarPorIdsComVolumes(@Param("ids") List<Long> ids);
}
