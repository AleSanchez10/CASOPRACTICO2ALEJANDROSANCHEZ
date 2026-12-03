package cr.ac.cine.repository;

import cr.ac.cine.domain.Reserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {
    List<Reserva> findByUsuarioIdOrderByFechaCreacionDesc(Long usuarioId);
    Optional<Reserva> findByIdAndUsuarioId(Long id, Long usuarioId);
    @Query("select r.funcion.id from Reserva r where r.id = :id and r.usuario.id = :usuarioId")
    Optional<Long> buscarFuncionDeReserva(@Param("id") Long id, @Param("usuarioId") Long usuarioId);

    boolean existsByFuncionId(Long funcionId);

    @Query("select coalesce(sum(r.cantidad), 0) from Reserva r where r.funcion.id = :id and r.estado = 'CONFIRMADA'")
    long entradasConfirmadas(@Param("id") Long id);
}
