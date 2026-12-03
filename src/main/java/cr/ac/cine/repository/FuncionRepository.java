package cr.ac.cine.repository;

import cr.ac.cine.domain.Funcion;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface FuncionRepository extends JpaRepository<Funcion, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from Funcion f where f.id = :id")
    Optional<Funcion> bloquear(@Param("id") Long id);

    @Query("""
        select f from Funcion f join fetch f.pelicula p
        where f.activa = true and p.activa = true and f.fechaHora > :ahora
          and f.fechaHora >= :desde and f.fechaHora < :hasta
          and lower(p.genero) like lower(:genero)
          and lower(p.titulo) like lower(:titulo)
        order by f.fechaHora
        """)
    List<Funcion> cartelera(@Param("ahora") LocalDateTime ahora, @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta, @Param("genero") String genero, @Param("titulo") String titulo);

    boolean existsBySalaIgnoreCaseAndFechaHoraAndIdNot(String sala, LocalDateTime fechaHora, Long id);
}
