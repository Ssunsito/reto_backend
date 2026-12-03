package com.banco.cuentas.service;

import com.banco.cuentas.dto.ReporteEstadoCuentaDTO;

import java.util.List;

public interface ReporteService {

    List<ReporteEstadoCuentaDTO> generarEstadoCuenta(String rangoFechas, String clienteRef);
}