package com.banco.cuentas.repository;

import com.banco.cuentas.domain.model.Movimiento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface MovimientoRepository extends JpaRepository<Movimiento, Long> {

    @EntityGraph(attributePaths = {"cuenta", "cuenta.cliente"})
    List<Movimiento> findAllByOrderByFechaDescIdDesc();

    @EntityGraph(attributePaths = {"cuenta", "cuenta.cliente"})
    Optional<Movimiento> findWithCuentaById(Long id);

    @Query("""
            SELECT m FROM Movimiento m
            JOIN FETCH m.cuenta c
            JOIN FETCH c.cliente cl
            WHERE cl.clienteId = :clienteId
              AND m.fecha >= :desde
              AND m.fecha <= :hasta
            ORDER BY m.fecha DESC, m.id DESC
            """)
    List<Movimiento> findByClienteAndFechaBetween(
            @Param("clienteId") String clienteId,
            @Param("desde") OffsetDateTime desde,
            @Param("hasta") OffsetDateTime hasta
    );

    boolean existsByCuentaId(Long cuentaId);
}