package ec.uteq.ssdc.convocatorias;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface ConvocatoriaRepository extends JpaRepository<Convocatoria, Long> {

    /** Bloquea la fila para que dos publicaciones simultaneas no emitan el evento dos veces. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Convocatoria c where c.id = :id")
    Optional<Convocatoria> buscarParaPublicar(@Param("id") Long id);
}
