package com.banco.cuentas.repository;

import com.banco.cuentas.domain.model.Cuenta;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CuentaRepository extends JpaRepository<Cuenta, Long> {

    @EntityGraph(attributePaths = "cliente")
    List<Cuenta> findAll();

    @EntityGraph(attributePaths = "cliente")
    Optional<Cuenta> findByNumeroCuenta(String numeroCuenta);

    @EntityGraph(attributePaths = "cliente")
    Optional<Cuenta> findWithClienteById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cuenta c JOIN FETCH c.cliente WHERE c.numeroCuenta = :numeroCuenta")
    Optional<Cuenta> findByNumeroCuentaForUpdate(@Param("numeroCuenta") String numeroCuenta);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cuenta c JOIN FETCH c.cliente WHERE c.id = :id")
    Optional<Cuenta> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = "cliente")
    List<Cuenta> findByClienteClienteId(String clienteId);

    boolean existsByNumeroCuenta(String numeroCuenta);

    boolean existsByClienteClienteId(String clienteId);
}