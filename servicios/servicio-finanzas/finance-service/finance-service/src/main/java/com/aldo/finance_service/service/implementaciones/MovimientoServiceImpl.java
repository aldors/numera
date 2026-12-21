package com.aldo.finance_service.service.implementaciones;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aldo.finance_service.dto.movimiento.MovimientoRequest;
import com.aldo.finance_service.dto.movimiento.MovimientoResponse;
import com.aldo.finance_service.entity.Categoria;
import com.aldo.finance_service.entity.Cuenta;
import com.aldo.finance_service.entity.Movimiento;
import com.aldo.finance_service.enums.TipoCategoria;
import com.aldo.finance_service.enums.TipoCuenta;
import com.aldo.finance_service.enums.TipoEntidadHistorial;
import com.aldo.finance_service.enums.TipoMovimiento;
import com.aldo.finance_service.enums.TipoOperacionHistorial;
import com.aldo.finance_service.exception.CategoriaNoEncontradaException;
import com.aldo.finance_service.exception.CuentaNoEncontradaException;
import com.aldo.finance_service.exception.DeudaInsuficienteException;
import com.aldo.finance_service.exception.LimiteCreditoExcedidoException;
import com.aldo.finance_service.exception.MovimientoDatosInvalidosException;
import com.aldo.finance_service.exception.SaldoInsuficienteException;
import com.aldo.finance_service.mapper.MovimientoMapper;
import com.aldo.finance_service.repository.CategoriaRepository;
import com.aldo.finance_service.repository.CuentaRepository;
import com.aldo.finance_service.repository.MovimientoRepository;
import com.aldo.finance_service.security.CurrentUserService;
import com.aldo.finance_service.service.interfaces.HistorialCambioService;
import com.aldo.finance_service.service.interfaces.MovimientoService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class MovimientoServiceImpl implements MovimientoService {

    private static final BigDecimal CERO = BigDecimal.ZERO;

    private final MovimientoRepository movimientoRepository;
    private final CuentaRepository cuentaRepository;
    private final CategoriaRepository categoriaRepository;
    private final MovimientoMapper movimientoMapper;
    private final CurrentUserService currentUserService;
    private final HistorialCambioService historialCambioService;

    @Override
    public MovimientoResponse crear(MovimientoRequest request) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        Cuenta cuenta = obtenerCuenta(request.getCuentaId(), usuarioId);

        Cuenta cuentaDestino = null;
        Categoria categoria = null;

        validarEstructuraMovimiento(request);

        if (request.getTipo() == TipoMovimiento.TRANSFERENCIA) {

            cuentaDestino = obtenerCuenta(request.getCuentaDestinoId(), usuarioId);

            validarTransferencia(cuenta, cuentaDestino);

        } else {

            TipoCategoria tipoCategoria = request.getTipo() == TipoMovimiento.INGRESO
                    ? TipoCategoria.INGRESO
                    : TipoCategoria.GASTO;

            categoria = categoriaRepository.buscarCategoriaDisponible(
                request.getCategoriaId(),
                usuarioId,
                tipoCategoria
            ).orElseThrow(CategoriaNoEncontradaException::new);
        }

        BigDecimal monto = request.getMonto();

        validarMonto(monto);

        // Se aplican las reglas de negocio antes de guardar el movimiento.
        aplicarEfectoMovimiento(cuenta, cuentaDestino, request.getTipo(), monto);

        Movimiento movimiento = Movimiento.builder()
            .cuenta(cuenta)
            .cuentaDestino(cuentaDestino)
            .categoria(categoria)
            .tipo(request.getTipo())
            .monto(monto)
            .descripcion(request.getDescripcion() != null ? request.getDescripcion().trim() : null)
            .fechaMovimiento(request.getFechaMovimiento())
            .build();

        cuentaRepository.save(cuenta);

        if (cuentaDestino != null) {
            cuentaRepository.save(cuentaDestino);
        }

        Movimiento movimientoGuardado = movimientoRepository.save(movimiento);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.MOVIMIENTO,
            movimientoGuardado.getId(),
            TipoOperacionHistorial.CREACION,
            null,
            obtenerDatosMovimiento(movimientoGuardado)
        );

        return movimientoMapper.toResponse(movimientoGuardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MovimientoResponse> listar() {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        return movimientoRepository.buscarActivosPorUsuario(usuarioId)
            .stream()
            .map(movimientoMapper::toResponse)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MovimientoResponse obtener(UUID movimientoId) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        Movimiento movimiento = movimientoRepository.buscarPorIdYUsuario(movimientoId, usuarioId)
            .orElseThrow(() ->new MovimientoDatosInvalidosException("El movimiento no existe o no está disponible"));

        return movimientoMapper.toResponse(movimiento);
    }

    @Override
    public MovimientoResponse actualizar(UUID movimientoId, MovimientoRequest request) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        Movimiento movimiento = movimientoRepository.buscarPorIdYUsuario(movimientoId, usuarioId)
            .orElseThrow(() -> new MovimientoDatosInvalidosException("El movimiento no existe o no está disponible"));

        Map<String, Object> datosAnteriores = obtenerDatosMovimiento(movimiento);

        // 1. Revertir el efecto del movimiento anterior.
        revertirEfectoMovimiento(movimiento);

        // 2. Validar la nueva configuración.
        validarEstructuraMovimiento(request);

        Cuenta cuenta = obtenerCuenta(request.getCuentaId(), usuarioId);

        Cuenta cuentaDestino = null;
        Categoria categoria = null;

        if (request.getTipo() == TipoMovimiento.TRANSFERENCIA) {
    
            cuentaDestino = obtenerCuenta(request.getCuentaDestinoId(), usuarioId);
            validarTransferencia(cuenta, cuentaDestino);

        } else {

            TipoCategoria tipoCategoria = request.getTipo() == TipoMovimiento.INGRESO
                    ? TipoCategoria.INGRESO
                    : TipoCategoria.GASTO;

            categoria = categoriaRepository.buscarCategoriaDisponible(request.getCategoriaId(), usuarioId, tipoCategoria)
                .orElseThrow(CategoriaNoEncontradaException::new);
        }

        validarMonto(request.getMonto());

        // 3. Aplicar el efecto del nuevo movimiento.
        aplicarEfectoMovimiento(cuenta, cuentaDestino, request.getTipo(), request.getMonto());

        // 4. Actualizar los datos del movimiento.
        movimiento.setCuenta(cuenta);
        movimiento.setCuentaDestino(cuentaDestino);
        movimiento.setCategoria(categoria);
        movimiento.setTipo(request.getTipo());
        movimiento.setMonto(request.getMonto());
        movimiento.setDescripcion(request.getDescripcion() != null ? request.getDescripcion().trim() : null);
        movimiento.setFechaMovimiento(request.getFechaMovimiento());

        // 5. Guardar y registrar el historial.
        Movimiento movimientoActualizado = movimientoRepository.save(movimiento);

        Map<String, Object> datosNuevos = obtenerDatosMovimiento(movimientoActualizado);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.MOVIMIENTO,
            movimientoActualizado.getId(),
            TipoOperacionHistorial.EDICION,
            datosAnteriores,
            datosNuevos
        );

        return movimientoMapper.toResponse(movimientoActualizado);
    }
    
    @Override
    public void eliminar(UUID movimientoId) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        Movimiento movimiento = movimientoRepository.buscarPorIdYUsuario(movimientoId, usuarioId)
            .orElseThrow(() -> new MovimientoDatosInvalidosException("El movimiento no existe o no está disponible"));

        Map<String, Object> datosAnteriores = obtenerDatosMovimiento(movimiento);

        // 1. Revertir el efecto del movimiento.
        revertirEfectoMovimiento(movimiento);

        // 2. Marcar el movimiento como eliminado.
        movimiento.setFechaEliminacion(Instant.now());

        movimientoRepository.save(movimiento);

        // 3. Registrar la eliminación.
        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.MOVIMIENTO,
            movimiento.getId(),
            TipoOperacionHistorial.ELIMINACION,
            datosAnteriores,
            obtenerDatosMovimiento(movimiento)
        );
    }


    private Cuenta obtenerCuenta(UUID cuentaId, UUID usuarioId) {

        if (cuentaId == null) {
            throw new MovimientoDatosInvalidosException("La cuenta es obligatoria");
        }

        return cuentaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(cuentaId, usuarioId)
            .orElseThrow(CuentaNoEncontradaException::new);
    }

    private void validarEstructuraMovimiento(MovimientoRequest request) {

        if (request.getTipo() == null) {
            throw new MovimientoDatosInvalidosException("El tipo de movimiento es obligatorio");
        }

        if (request.getTipo() == TipoMovimiento.TRANSFERENCIA) {

            if (request.getCuentaDestinoId() == null) {
                throw new MovimientoDatosInvalidosException("La cuenta de destino es obligatoria para una transferencia");
            }

            if (request.getCategoriaId() != null) {
                throw new MovimientoDatosInvalidosException("Una transferencia no debe tener categoría");
            }

        } else {

            if (request.getCuentaDestinoId() != null) {
                throw new MovimientoDatosInvalidosException("Los ingresos y gastos no deben tener cuenta de destino");
            }

            if (request.getCategoriaId() == null) {
                throw new MovimientoDatosInvalidosException("La categoría es obligatoria para ingresos y gastos");
            }
        }
    }

    private void validarTransferencia(Cuenta origen, Cuenta destino) {

        if (origen.getId().equals(destino.getId())) {
            throw new MovimientoDatosInvalidosException("La cuenta de origen y destino no pueden ser iguales" );
        }

        if (origen.getTipo() == TipoCuenta.CREDITO) {
            throw new MovimientoDatosInvalidosException("No se permiten transferencias desde cuentas de crédito");
        }
    }

    private void validarMonto(BigDecimal monto) {

        if (monto == null || monto.compareTo(CERO) <= 0) {
            throw new MovimientoDatosInvalidosException("El monto debe ser mayor que cero");
        }

        if (monto.scale() > 2) {
            throw new MovimientoDatosInvalidosException("El monto no puede tener más de dos decimales");
        }
    }

    private void aplicarEfectoMovimiento(Cuenta cuenta,Cuenta cuentaDestino,TipoMovimiento tipo,BigDecimal monto) {

        switch (tipo) {

            case INGRESO -> aplicarIngreso(cuenta, monto);

            case GASTO -> aplicarGasto(cuenta, monto);

            case TRANSFERENCIA -> aplicarTransferencia(
                cuenta,
                cuentaDestino,
                monto
            );
        }
    }

    private void aplicarIngreso(Cuenta cuenta, BigDecimal monto) {

        if (cuenta.getTipo() == TipoCuenta.CREDITO) {
            reducirDeuda(cuenta, monto);

        } else {
            cuenta.setSaldoActual(cuenta.getSaldoActual().add(monto));
        }
    }

    private void aplicarGasto(Cuenta cuenta, BigDecimal monto) {

        if (cuenta.getTipo() == TipoCuenta.CREDITO) {

            BigDecimal nuevaDeuda = cuenta.getDeudaActual().add(monto);

            if (nuevaDeuda.compareTo(cuenta.getLimiteCredito()) > 0) {
                throw new LimiteCreditoExcedidoException();
            }

            cuenta.setDeudaActual(nuevaDeuda);

        } else {

            BigDecimal nuevoSaldo = cuenta.getSaldoActual().subtract(monto);

            if (nuevoSaldo.compareTo(CERO) < 0) {
                throw new SaldoInsuficienteException();
            }

            cuenta.setSaldoActual(nuevoSaldo);
        }
    }

    private void aplicarTransferencia(Cuenta origen, Cuenta destino, BigDecimal monto) {

        // La cuenta de origen nunca puede ser de crédito.
        BigDecimal nuevoSaldoOrigen = origen.getSaldoActual().subtract(monto);

        if (nuevoSaldoOrigen.compareTo(CERO) < 0) {
            throw new SaldoInsuficienteException();
        }

        origen.setSaldoActual(nuevoSaldoOrigen);

        if (destino.getTipo() == TipoCuenta.CREDITO) {
            reducirDeuda(destino, monto);

        } else {
            destino.setSaldoActual(destino.getSaldoActual().add(monto) );
        }

    }

    private void reducirDeuda(Cuenta cuenta, BigDecimal monto) {

        if (monto.compareTo(cuenta.getDeudaActual()) > 0) {
            throw new DeudaInsuficienteException();
        }

        cuenta.setDeudaActual(cuenta.getDeudaActual().subtract(monto));
    }


    private Map<String, Object> obtenerDatosMovimiento(Movimiento movimiento) {

        Map<String, Object> datos = new LinkedHashMap<>();

        datos.put("tipo", movimiento.getTipo());
        datos.put("cuentaId", movimiento.getCuenta().getId());

        datos.put(
            "cuentaDestinoId",
            movimiento.getCuentaDestino() != null
                ? movimiento.getCuentaDestino().getId()
                : null
        );

        datos.put(
            "categoriaId",
            movimiento.getCategoria() != null
                ? movimiento.getCategoria().getId()
                : null
        );

        datos.put("monto", movimiento.getMonto());
        datos.put("descripcion", movimiento.getDescripcion());
        datos.put("fechaMovimiento", movimiento.getFechaMovimiento());
        datos.put("fechaEliminacion", movimiento.getFechaEliminacion());

        return datos;
    }

    private void revertirEfectoMovimiento(Movimiento movimiento) {

        Cuenta cuenta = movimiento.getCuenta();
        Cuenta cuentaDestino = movimiento.getCuentaDestino();
        BigDecimal monto = movimiento.getMonto();

        switch (movimiento.getTipo()) {

            case INGRESO -> {

                if (cuenta.getTipo() == TipoCuenta.CREDITO) {

                    BigDecimal nuevaDeuda = cuenta.getDeudaActual().add(monto);

                    if (nuevaDeuda.compareTo(cuenta.getLimiteCredito()) > 0) {
                        throw new LimiteCreditoExcedidoException();
                    }

                    cuenta.setDeudaActual(nuevaDeuda);

                } else {

                    BigDecimal nuevoSaldo = cuenta.getSaldoActual().subtract(monto);

                    if (nuevoSaldo.compareTo(CERO) < 0) {
                        throw new SaldoInsuficienteException();
                    }

                    cuenta.setSaldoActual(nuevoSaldo);
                }
            }

            case GASTO -> {

                if (cuenta.getTipo() == TipoCuenta.CREDITO) {
                    reducirDeuda(cuenta, monto);

                } else {
                    cuenta.setSaldoActual(cuenta.getSaldoActual().add(monto));
                }
            }

            case TRANSFERENCIA -> {

                cuenta.setSaldoActual(cuenta.getSaldoActual().add(monto));

                if (cuentaDestino.getTipo() == TipoCuenta.CREDITO) {

                    BigDecimal nuevaDeuda = cuentaDestino.getDeudaActual().add(monto);

                    if (nuevaDeuda.compareTo(cuentaDestino.getLimiteCredito()) > 0) {
                        throw new LimiteCreditoExcedidoException();
                    }

                    cuentaDestino.setDeudaActual(nuevaDeuda);

                } else {

                    BigDecimal nuevoSaldoDestino = cuentaDestino.getSaldoActual().subtract(monto);

                    if (nuevoSaldoDestino.compareTo(CERO) < 0) {
                        throw new SaldoInsuficienteException();
                    }

                    cuentaDestino.setSaldoActual(nuevoSaldoDestino);
                }
            }
        }
    }

}
