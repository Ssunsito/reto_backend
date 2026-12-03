-- =============================================================================
-- Script de Base de Datos: Plataforma Bancaria (Microservicios)
-- Motor: PostgreSQL 16
-- Nota: Diseñado para ejecución automatizada vía psql / Docker Entrypoint.
-- =============================================================================

CREATE DATABASE db_clientes;
CREATE DATABASE db_cuentas;

-- =============================================================================
-- BASE DE DATOS 1: db_clientes (Microservicio de Persona y Cliente)
-- =============================================================================
\connect db_clientes;

CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE persona (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    genero VARCHAR(20) NOT NULL,
    edad INTEGER NOT NULL CHECK (edad >= 18 AND edad <= 120),
    identificacion VARCHAR(20) NOT NULL UNIQUE,
    direccion VARCHAR(200) NOT NULL,
    telefono VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE cliente (
    persona_id BIGINT PRIMARY KEY REFERENCES persona(id) ON DELETE CASCADE,
    cliente_id VARCHAR(50) NOT NULL UNIQUE,
    contrasena VARCHAR(255) NOT NULL,
    estado BOOLEAN NOT NULL DEFAULT TRUE,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_persona_identificacion ON persona(identificacion);
CREATE INDEX idx_cliente_cliente_id ON cliente(cliente_id);

-- Datos semilla iniciales (Caso de Uso 1: Creación de Usuarios)
-- Contraseñas almacenadas de forma segura con BCrypt (1234, 5678, 1245)
INSERT INTO persona (nombre, genero, edad, identificacion, direccion, telefono) VALUES
    ('Jose Lema', 'Masculino', 32, '1710010011', 'Otavalo sn y principal', '098254785'),
    ('Marianela Montalvo', 'Femenino', 29, '1710010022', 'Amazonas y NNUU', '097548965'),
    ('Juan Osorio', 'Masculino', 35, '1710010033', '13 junio y Equinoccial', '098874587');

INSERT INTO cliente (persona_id, cliente_id, contrasena, estado) VALUES
    ((SELECT id FROM persona WHERE identificacion = '1710010011'), 'CLI-001', crypt('1234', gen_salt('bf', 10)), TRUE),
    ((SELECT id FROM persona WHERE identificacion = '1710010022'), 'CLI-002', crypt('5678', gen_salt('bf', 10)), TRUE),
    ((SELECT id FROM persona WHERE identificacion = '1710010033'), 'CLI-003', crypt('1245', gen_salt('bf', 10)), TRUE);

-- =============================================================================
-- BASE DE DATOS 2: db_cuentas (Microservicio de Cuenta, Movimientos y Reportes)
-- =============================================================================
\connect db_cuentas;

-- Proyección local sincronizada asíncronamente desde ms-clientes vía RabbitMQ
CREATE TABLE cliente_replica (
    cliente_id VARCHAR(50) PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    identificacion VARCHAR(20) NOT NULL UNIQUE,
    estado BOOLEAN NOT NULL,
    ultima_actualizacion TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Tabla de idempotencia para garantizar procesamiento único de eventos RabbitMQ
CREATE TABLE processed_event (
    event_id VARCHAR(100) PRIMARY KEY,
    event_type VARCHAR(60) NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE cuenta (
    id BIGSERIAL PRIMARY KEY,
    numero_cuenta VARCHAR(30) NOT NULL UNIQUE,
    tipo_cuenta VARCHAR(20) NOT NULL CHECK (tipo_cuenta IN ('Ahorro', 'Ahorros', 'Corriente')),
    saldo_inicial NUMERIC(15, 2) NOT NULL CHECK (saldo_inicial >= 0),
    saldo_disponible NUMERIC(15, 2) NOT NULL CHECK (saldo_disponible >= 0),
    estado BOOLEAN NOT NULL DEFAULT TRUE,
    cliente_id VARCHAR(50) NOT NULL REFERENCES cliente_replica(cliente_id),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE movimiento (
    id BIGSERIAL PRIMARY KEY,
    fecha TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    tipo_movimiento VARCHAR(20) NOT NULL CHECK (tipo_movimiento IN ('Deposito', 'Retiro')),
    valor NUMERIC(15, 2) NOT NULL,
    saldo NUMERIC(15, 2) NOT NULL CHECK (saldo >= 0),
    cuenta_id BIGINT NOT NULL REFERENCES cuenta(id) ON DELETE RESTRICT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_cuenta_cliente_id ON cuenta(cliente_id);
CREATE INDEX idx_cuenta_numero ON cuenta(numero_cuenta);
CREATE INDEX idx_movimiento_cuenta_fecha ON movimiento(cuenta_id, fecha DESC);

-- Réplica inicial sincronizada con los clientes semilla
INSERT INTO cliente_replica (cliente_id, nombre, identificacion, estado) VALUES
    ('CLI-001', 'Jose Lema', '1710010011', TRUE),
    ('CLI-002', 'Marianela Montalvo', '1710010022', TRUE),
    ('CLI-003', 'Juan Osorio', '1710010033', TRUE);

-- Datos semilla iniciales (Caso de Uso 2: Creación de Cuentas de Usuario)
INSERT INTO cuenta (numero_cuenta, tipo_cuenta, saldo_inicial, saldo_disponible, estado, cliente_id) VALUES
    ('478758', 'Ahorro', 2000.00, 2000.00, TRUE, 'CLI-001'),
    ('225487', 'Corriente', 100.00, 100.00, TRUE, 'CLI-002'),
    ('495878', 'Ahorros', 0.00, 0.00, TRUE, 'CLI-003'),
    ('496825', 'Ahorros', 540.00, 540.00, TRUE, 'CLI-002');