package com.banco.cuentas.repository;

import com.banco.cuentas.domain.model.ClienteReplica;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ClienteReplicaRepository extends JpaRepository<ClienteReplica, String> {

    Optional<ClienteReplica> findByIdentificacion(String identificacion);

    Optional<ClienteReplica> findFirstByNombreIgnoreCase(String nombre);
}