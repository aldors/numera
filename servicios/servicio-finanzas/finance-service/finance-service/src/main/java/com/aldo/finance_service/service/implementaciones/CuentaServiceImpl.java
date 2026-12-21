package com.aldo.finance_service.service.implementaciones;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aldo.finance_service.dto.CuentaResponse;
import com.aldo.finance_service.dto.ActualizarCuentaRequest;
import com.aldo.finance_service.dto.CrearCuentaRequest;
import com.aldo.finance_service.entity.Cuenta;
import com.aldo.finance_service.enums.TipoCuenta;
import com.aldo.finance_service.enums.TipoEntidadHistorial;
import com.aldo.finance_service.enums.TipoOperacionHistorial;
import com.aldo.finance_service.exception.CuentaConMovimientosException;
import com.aldo.finance_service.exception.CuentaNoEncontradaException;
import com.aldo.finance_service.exception.DatosCuentaInvalidosException;
import com.aldo.finance_service.mapper.CuentaMapper;
import com.aldo.finance_service.repository.CuentaRepository;
import com.aldo.finance_service.repository.MovimientoRepository;
import com.aldo.finance_service.security.CurrentUserService;
import com.aldo.finance_service.service.interfaces.CuentaService;
import com.aldo.finance_service.service.interfaces.HistorialCambioService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class CuentaServiceImpl implements CuentaService {

    private static final BigDecimal CERO = BigDecimal.ZERO;

    private final CuentaRepository cuentaRepository;
    private final MovimientoRepository movimientoRepository;
    private final CuentaMapper cuentaMapper;
    private final CurrentUserService currentUserService;
    private final HistorialCambioService historialCambioService;

    @Override
    public CuentaResponse crear(CrearCuentaRequest request) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        String nombre = validarNombre(request.getNombre());

        Cuenta.CuentaBuilder cuenta = Cuenta.builder()
            .usuarioId(usuarioId)
            .nombre(nombre)
            .tipo(request.getTipo());

        validarDatosCreacion(request, cuenta);

        Cuenta cuentaGuardada = cuentaRepository.save(cuenta.build());

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.CUENTA,
            cuentaGuardada.getId(),
            TipoOperacionHistorial.CREACION,
            null,
            obtenerDatosCuenta(cuentaGuardada)
        );

        return cuentaMapper.toResponse(cuentaGuardada);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CuentaResponse> listar() {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        return cuentaRepository.findAllByUsuarioIdAndFechaEliminacionIsNull(usuarioId)
            .stream()
            .map(cuentaMapper::toResponse)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CuentaResponse obtener(UUID cuentaId) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        Cuenta cuenta = buscarCuenta(cuentaId, usuarioId);

        return cuentaMapper.toResponse(cuenta);
    }

    @Override
    public CuentaResponse actualizar(UUID cuentaId, ActualizarCuentaRequest request) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        Cuenta cuenta = buscarCuenta(cuentaId, usuarioId);

        Map<String, Object> datosAnteriores = obtenerDatosCuenta(cuenta);

        cuenta.setNombre(validarNombre(request.getNombre()));

        if (cuenta.getTipo() == TipoCuenta.CREDITO) {

            BigDecimal nuevoLimite = validarImporte(
                request.getLimiteCredito(),
                "El límite de crédito es obligatorio"
            );

            if (nuevoLimite.compareTo(CERO) <= 0) {
                throw new DatosCuentaInvalidosException("El límite de crédito debe ser mayor que cero");
            }

            if (nuevoLimite.compareTo(cuenta.getDeudaActual()) < 0) {
                throw new DatosCuentaInvalidosException("El límite de crédito no puede ser inferior a la deuda actual");
            }

            cuenta.setLimiteCredito(nuevoLimite);

        } else if (request.getLimiteCredito() != null) {
            throw new DatosCuentaInvalidosException("Las cuentas que no son de crédito no tienen límite de crédito");
        }

        Cuenta cuentaActualizada = cuentaRepository.save(cuenta);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.CUENTA,
            cuentaActualizada.getId(),
            TipoOperacionHistorial.EDICION,
            datosAnteriores,
            obtenerDatosCuenta(cuentaActualizada)
        );

        return cuentaMapper.toResponse(cuentaActualizada);
    }

    @Override
    public void eliminar(UUID cuentaId) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        Cuenta cuenta = buscarCuenta(cuentaId, usuarioId);

        if (movimientoRepository.existeMovimientoAsociado(cuentaId)) {
            throw new CuentaConMovimientosException();
        }

        Map<String, Object> datosAnteriores = obtenerDatosCuenta(cuenta);

        cuenta.setFechaEliminacion(Instant.now());

        Cuenta cuentaEliminada = cuentaRepository.save(cuenta);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.CUENTA,
            cuentaEliminada.getId(),
            TipoOperacionHistorial.ELIMINACION,
            datosAnteriores,
            obtenerDatosCuenta(cuentaEliminada)
        );

    }


    private Cuenta buscarCuenta(UUID cuentaId, UUID usuarioId) {

        return cuentaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(cuentaId, usuarioId)
            .orElseThrow(CuentaNoEncontradaException::new);
    }

    private void validarDatosCreacion(CrearCuentaRequest request, Cuenta.CuentaBuilder cuenta) {

        if (request.getTipo() == null) {
            throw new DatosCuentaInvalidosException("El tipo de cuenta es obligatorio");
        }

        if (request.getTipo() == TipoCuenta.CREDITO) {

            BigDecimal limite = validarImporte(
                request.getLimiteCredito(),
                "El límite de crédito es obligatorio"
            );

            BigDecimal deuda = request.getDeudaActual() == null
                ? CERO
                : validarImporte(
                    request.getDeudaActual(),
                    "La deuda actual no es válida"
                );

            if (limite.compareTo(CERO) <= 0) {
                throw new DatosCuentaInvalidosException("El límite de crédito debe ser mayor que cero");
            }

            if (deuda.compareTo(limite) > 0) {
                throw new DatosCuentaInvalidosException("La deuda actual no puede superar el límite de crédito");
            }

            if (request.getSaldoInicial() != null && request.getSaldoInicial().compareTo(CERO) != 0) {
                throw new DatosCuentaInvalidosException("Una cuenta de crédito no utiliza saldo inicial");
            }

            if (request.getDeudaActual() != null && deuda.compareTo(CERO) < 0) {
                throw new DatosCuentaInvalidosException("La deuda actual no puede ser negativa");
            }

            cuenta.saldoInicial(CERO)
                .saldoActual(CERO)
                .limiteCredito(limite)
                .deudaActual(deuda);

        } else {

            if (request.getLimiteCredito() != null || request.getDeudaActual() != null) {
                throw new DatosCuentaInvalidosException("Solo las cuentas de crédito utilizan límite y deuda");
            }

            BigDecimal saldo = validarImporte(
                request.getSaldoInicial(),
                "El saldo inicial es obligatorio"
            );

            cuenta.saldoInicial(saldo)
                .saldoActual(saldo)
                .limiteCredito(null)
                .deudaActual(null);
        }
    }

    private BigDecimal validarImporte(BigDecimal importe, String mensajeNulo) {

        if (importe == null) {
            throw new DatosCuentaInvalidosException(mensajeNulo);
        }

        if (importe.compareTo(CERO) < 0) {
            throw new DatosCuentaInvalidosException("Los importes no pueden ser negativos");
        }

        try {
            return importe.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new DatosCuentaInvalidosException("Los importes no pueden tener más de dos decimales");
        }
    }

    private String validarNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {
            throw new DatosCuentaInvalidosException("El nombre de la cuenta es obligatorio");
        }

        String nombreNormalizado = nombre.trim();

        if (nombreNormalizado.length() > 80) {
            throw new DatosCuentaInvalidosException("El nombre no puede superar los 80 caracteres");
        }

        return nombreNormalizado;
    }


    private Map<String, Object> obtenerDatosCuenta(Cuenta cuenta) {

        Map<String, Object> datos = new LinkedHashMap<>();

        datos.put("nombre", cuenta.getNombre());
        datos.put("tipo", cuenta.getTipo());
        datos.put("saldoInicial", cuenta.getSaldoInicial());
        datos.put("saldoActual", cuenta.getSaldoActual());
        datos.put("limiteCredito", cuenta.getLimiteCredito());
        datos.put("deudaActual", cuenta.getDeudaActual());
        datos.put("fechaEliminacion", cuenta.getFechaEliminacion());

        return datos;
    }

}