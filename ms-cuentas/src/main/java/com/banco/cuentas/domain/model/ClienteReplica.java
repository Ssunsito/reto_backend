package main.java.com.banco.cuentas.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Entity
@Table(name = "cliente_replica")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClienteReplica {

    @Id
    @Column(name = "cliente_id", nullable = false, length = 50)
    private String clienteId;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, unique = true, length = 20)
    private String identificacion;

    @Column(nullable = false)
    private Boolean estado;

    @Column(name = "ultima_actualizacion", nullable = false)
    private OffsetDateTime ultimaActualizacion;

    @PrePersist
    @PreUpdate
    protected void onSync() {
        this.ultimaActualizacion = OffsetDateTime.now();
    }

    public boolean estaActivo() {
        return Boolean.TRUE.equals(this.estado);
    }
}