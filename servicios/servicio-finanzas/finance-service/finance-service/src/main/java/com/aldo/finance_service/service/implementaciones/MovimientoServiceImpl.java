package com.aldo.finance_service.service.implementaciones;

import java.math.BigDecimal;
import java.util.List;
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
import com.aldo.finance_service.enums.TipoMovimiento;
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

        return movimientoMapper.toResponse(movimientoRepository.save(movimiento));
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
}
