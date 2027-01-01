package com.aldo.finance_service.service.Implementaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aldo.finance_service.dto.ActualizarCuentaRequest;
import com.aldo.finance_service.dto.CrearCuentaRequest;
import com.aldo.finance_service.dto.CuentaResponse;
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
import com.aldo.finance_service.service.implementaciones.CuentaServiceImpl;
import com.aldo.finance_service.service.interfaces.HistorialCambioService;

@ExtendWith(MockitoExtension.class)
public class CuentaServiceImplTest {

    @Mock
    private CuentaRepository cuentaRepository;

    @Mock
    private MovimientoRepository movimientoRepository;

    @Mock
    private CuentaMapper cuentaMapper;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private HistorialCambioService historialCambioService;

    @InjectMocks
    private CuentaServiceImpl cuentaService;

    private UUID usuarioId;
    private UUID cuentaId;

    private CrearCuentaRequest crearDebitoRequest;
    private CrearCuentaRequest crearCreditoRequest;
    private ActualizarCuentaRequest actualizarRequest;

    private Cuenta cuentaDebito;
    private Cuenta cuentaCredito;
    private CuentaResponse cuentaResponse;

    @BeforeEach
    void setUp() {

        usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        cuentaId = UUID.fromString("22222222-2222-2222-2222-222222222222");

        crearDebitoRequest = new CrearCuentaRequest();
        crearDebitoRequest.setNombre("  Cuenta Nómina  ");
        crearDebitoRequest.setTipo(TipoCuenta.DEBITO);
        crearDebitoRequest.setSaldoInicial(new BigDecimal("1500.50"));

        crearCreditoRequest = new CrearCuentaRequest();
        crearCreditoRequest.setNombre("Tarjeta Oro");
        crearCreditoRequest.setTipo(TipoCuenta.CREDITO);
        crearCreditoRequest.setLimiteCredito(new BigDecimal("5000.00"));
        crearCreditoRequest.setDeudaActual(new BigDecimal("1000.00"));

        actualizarRequest = new ActualizarCuentaRequest();
        actualizarRequest.setNombre("  Cuenta Actualizada  ");

        cuentaDebito = Cuenta.builder()
                .id(cuentaId)
                .usuarioId(usuarioId)
                .nombre("Cuenta Nómina")
                .tipo(TipoCuenta.DEBITO)
                .saldoInicial(new BigDecimal("1500.50"))
                .saldoActual(new BigDecimal("1500.50"))
                .limiteCredito(null)
                .deudaActual(null)
                .fechaCreacion(Instant.now())
                .fechaActualizacion(Instant.now())
                .build();

        cuentaCredito = Cuenta.builder()
                .id(cuentaId)
                .usuarioId(usuarioId)
                .nombre("Tarjeta Oro")
                .tipo(TipoCuenta.CREDITO)
                .saldoInicial(BigDecimal.ZERO)
                .saldoActual(BigDecimal.ZERO)
                .limiteCredito(new BigDecimal("5000.00"))
                .deudaActual(new BigDecimal("1000.00"))
                .fechaCreacion(Instant.now())
                .fechaActualizacion(Instant.now())
                .build();

        cuentaResponse = CuentaResponse.builder()
                .id(cuentaId)
                .nombre("Cuenta Nómina")
                .tipo(TipoCuenta.DEBITO)
                .saldoInicial(new BigDecimal("1500.50"))
                .saldoActual(new BigDecimal("1500.50"))
                .disponible(new BigDecimal("1500.50"))
                .build();
    }

    //happy path

    @Test
    void crear_deberiaCrearCuentaNoCreditoYRegistrarHistorial() {

        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(cuentaRepository.save(any(Cuenta.class))).thenAnswer(invocation -> {
            Cuenta cuenta = invocation.getArgument(0);
            cuenta.setId(cuentaId);
            return cuenta;
        });
        when(cuentaMapper.toResponse(any(Cuenta.class))).thenReturn(cuentaResponse);

        CuentaResponse response = cuentaService.crear(crearDebitoRequest);

        assertNotNull(response);
        assertEquals(cuentaResponse, response);

        ArgumentCaptor<Cuenta> cuentaCaptor = ArgumentCaptor.forClass(Cuenta.class);
        verify(cuentaRepository).save(cuentaCaptor.capture());
        Cuenta cuentaGuardada = cuentaCaptor.getValue();
        assertEquals(usuarioId, cuentaGuardada.getUsuarioId());
        assertEquals("Cuenta Nómina", cuentaGuardada.getNombre());
        assertEquals(TipoCuenta.DEBITO, cuentaGuardada.getTipo());
        assertEquals(new BigDecimal("1500.50"), cuentaGuardada.getSaldoInicial());
        assertEquals(new BigDecimal("1500.50"), cuentaGuardada.getSaldoActual());
        assertNull(cuentaGuardada.getLimiteCredito());
        assertNull(cuentaGuardada.getDeudaActual());

        ArgumentCaptor<Object> datosNuevosCaptor = ArgumentCaptor.forClass(Object.class);
        verify(historialCambioService).registrar(
                eq(usuarioId),
                eq(TipoEntidadHistorial.CUENTA),
                eq(cuentaId),
                eq(TipoOperacionHistorial.CREACION),
                eq(null),
                datosNuevosCaptor.capture());
        @SuppressWarnings("unchecked")
        Map<String, Object> datosNuevos = (Map<String, Object>) datosNuevosCaptor.getValue();
        assertEquals("Cuenta Nómina", datosNuevos.get("nombre"));
        assertEquals(TipoCuenta.DEBITO, datosNuevos.get("tipo"));
        assertEquals(new BigDecimal("1500.50"), datosNuevos.get("saldoInicial"));
        assertNull(datosNuevos.get("limiteCredito"));
    }

    @Test
    void crear_deberiaCrearCuentaCreditoConDeudaPorDefectoCero() {

        crearCreditoRequest.setDeudaActual(null);
        CuentaResponse responseCredito = CuentaResponse.builder().id(cuentaId).tipo(TipoCuenta.CREDITO).build();

        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(cuentaRepository.save(any(Cuenta.class))).thenAnswer(invocation -> {
            Cuenta cuenta = invocation.getArgument(0);
            cuenta.setId(cuentaId);
            return cuenta;
        });
        when(cuentaMapper.toResponse(any(Cuenta.class))).thenReturn(responseCredito);

        CuentaResponse response = cuentaService.crear(crearCreditoRequest);

        assertNotNull(response);
        ArgumentCaptor<Cuenta> cuentaCaptor = ArgumentCaptor.forClass(Cuenta.class);
        verify(cuentaRepository).save(cuentaCaptor.capture());
        Cuenta cuentaGuardada = cuentaCaptor.getValue();
        assertEquals(TipoCuenta.CREDITO, cuentaGuardada.getTipo());
        assertEquals(BigDecimal.ZERO, cuentaGuardada.getSaldoInicial());
        assertEquals(BigDecimal.ZERO, cuentaGuardada.getSaldoActual());
        assertEquals(new BigDecimal("5000.00"), cuentaGuardada.getLimiteCredito());
        assertEquals(BigDecimal.ZERO, cuentaGuardada.getDeudaActual());
        verify(historialCambioService).registrar(eq(usuarioId), eq(TipoEntidadHistorial.CUENTA), eq(cuentaId),
                eq(TipoOperacionHistorial.CREACION), eq(null), any());
    }

    @Test
    void listar_deberiaRetornarCuentasDelUsuario() {

        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(cuentaRepository.findAllByUsuarioIdAndFechaEliminacionIsNull(usuarioId)).thenReturn(List.of(cuentaDebito));
        when(cuentaMapper.toResponse(cuentaDebito)).thenReturn(cuentaResponse);

        List<CuentaResponse> response = cuentaService.listar();

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals(cuentaResponse, response.get(0));
        verify(cuentaRepository).findAllByUsuarioIdAndFechaEliminacionIsNull(usuarioId);
    }

    @Test
    void obtener_deberiaRetornarCuentaCuandoExiste() {

        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(cuentaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(cuentaId, usuarioId))
                .thenReturn(Optional.of(cuentaDebito));
        when(cuentaMapper.toResponse(cuentaDebito)).thenReturn(cuentaResponse);

        CuentaResponse response = cuentaService.obtener(cuentaId);

        assertNotNull(response);
        assertEquals(cuentaResponse, response);
        verify(cuentaRepository).findByIdAndUsuarioIdAndFechaEliminacionIsNull(cuentaId, usuarioId);
    }

    @Test
    void actualizar_deberiaActualizarCuentaCreditoYRegistrarHistorial() {

        actualizarRequest.setLimiteCredito(new BigDecimal("6000.00"));
        Cuenta cuentaActualizada = Cuenta.builder()
                .id(cuentaId)
                .usuarioId(usuarioId)
                .nombre("Cuenta Actualizada")
                .tipo(TipoCuenta.CREDITO)
                .saldoInicial(BigDecimal.ZERO)
                .saldoActual(BigDecimal.ZERO)
                .limiteCredito(new BigDecimal("6000.00"))
                .deudaActual(new BigDecimal("1000.00"))
                .fechaCreacion(cuentaCredito.getFechaCreacion())
                .fechaActualizacion(Instant.now())
                .build();
        CuentaResponse responseCredito = CuentaResponse.builder().id(cuentaId).nombre("Cuenta Actualizada").build();

        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(cuentaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(cuentaId, usuarioId))
                .thenReturn(Optional.of(cuentaCredito));
        when(cuentaRepository.save(any(Cuenta.class))).thenReturn(cuentaActualizada);
        when(cuentaMapper.toResponse(cuentaActualizada)).thenReturn(responseCredito);

        CuentaResponse response = cuentaService.actualizar(cuentaId, actualizarRequest);

        assertNotNull(response);
        assertEquals("Cuenta Actualizada", response.getNombre());

        ArgumentCaptor<Object> datosAnterioresCaptor = ArgumentCaptor.forClass(Object.class);
        ArgumentCaptor<Object> datosNuevosCaptor = ArgumentCaptor.forClass(Object.class);
        verify(historialCambioService).registrar(
                eq(usuarioId),
                eq(TipoEntidadHistorial.CUENTA),
                eq(cuentaId),
                eq(TipoOperacionHistorial.EDICION),
                datosAnterioresCaptor.capture(),
                datosNuevosCaptor.capture());

        @SuppressWarnings("unchecked")
        Map<String, Object> datosAnteriores = (Map<String, Object>) datosAnterioresCaptor.getValue();
        @SuppressWarnings("unchecked")
        Map<String, Object> datosNuevos = (Map<String, Object>) datosNuevosCaptor.getValue();
        assertEquals("Tarjeta Oro", datosAnteriores.get("nombre"));
        assertEquals(new BigDecimal("5000.00"), datosAnteriores.get("limiteCredito"));
        assertEquals("Cuenta Actualizada", datosNuevos.get("nombre"));
        assertEquals(new BigDecimal("6000.00"), datosNuevos.get("limiteCredito"));
    }

    @Test
    void actualizar_deberiaActualizarCuentaNoCreditoSinCambiarLimite() {

        Cuenta cuentaActualizada = Cuenta.builder()
                .id(cuentaId)
                .usuarioId(usuarioId)
                .nombre("Cuenta Actualizada")
                .tipo(TipoCuenta.DEBITO)
                .saldoInicial(new BigDecimal("1500.50"))
                .saldoActual(new BigDecimal("1500.50"))
                .limiteCredito(null)
                .deudaActual(null)
                .build();
        CuentaResponse responseActualizada = CuentaResponse.builder().id(cuentaId).nombre("Cuenta Actualizada").build();

        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(cuentaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(cuentaId, usuarioId))
                .thenReturn(Optional.of(cuentaDebito));
        when(cuentaRepository.save(any(Cuenta.class))).thenReturn(cuentaActualizada);
        when(cuentaMapper.toResponse(cuentaActualizada)).thenReturn(responseActualizada);

        CuentaResponse response = cuentaService.actualizar(cuentaId, actualizarRequest);

        assertNotNull(response);
        assertEquals("Cuenta Actualizada", cuentaDebito.getNombre());
        assertNull(cuentaDebito.getLimiteCredito());
        verify(cuentaRepository).save(cuentaDebito);
        verify(historialCambioService).registrar(eq(usuarioId), eq(TipoEntidadHistorial.CUENTA), eq(cuentaId),
                eq(TipoOperacionHistorial.EDICION), any(), any());
    }

    @Test
    void eliminar_deberiaMarcarCuentaComoEliminadaYRegistrarHistorial() {

        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(cuentaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(cuentaId, usuarioId))
                .thenReturn(Optional.of(cuentaDebito));
        when(movimientoRepository.existeMovimientoAsociado(cuentaId)).thenReturn(false);
        when(cuentaRepository.save(any(Cuenta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        cuentaService.eliminar(cuentaId);

        ArgumentCaptor<Cuenta> cuentaCaptor = ArgumentCaptor.forClass(Cuenta.class);
        verify(cuentaRepository).save(cuentaCaptor.capture());
        Cuenta cuentaEliminada = cuentaCaptor.getValue();
        assertNotNull(cuentaEliminada.getFechaEliminacion());

        ArgumentCaptor<Object> datosAnterioresCaptor = ArgumentCaptor.forClass(Object.class);
        ArgumentCaptor<Object> datosNuevosCaptor = ArgumentCaptor.forClass(Object.class);
        verify(historialCambioService).registrar(
                eq(usuarioId),
                eq(TipoEntidadHistorial.CUENTA),
                eq(cuentaId),
                eq(TipoOperacionHistorial.ELIMINACION),
                datosAnterioresCaptor.capture(),
                datosNuevosCaptor.capture());

        @SuppressWarnings("unchecked")
        Map<String, Object> datosAnteriores = (Map<String, Object>) datosAnterioresCaptor.getValue();
        @SuppressWarnings("unchecked")
        Map<String, Object> datosNuevos = (Map<String, Object>) datosNuevosCaptor.getValue();
        assertNull(datosAnteriores.get("fechaEliminacion"));
        assertNotNull(datosNuevos.get("fechaEliminacion"));
    }

    //error path

    @Test
    void crear_deberiaLanzarExcepcionCuandoNombreEsNulo() {

        crearDebitoRequest.setNombre(null);
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);

        DatosCuentaInvalidosException ex = assertThrows(DatosCuentaInvalidosException.class,
                () -> cuentaService.crear(crearDebitoRequest));

        assertEquals("El nombre de la cuenta es obligatorio", ex.getMessage());
        verify(cuentaRepository, never()).save(any());
        verify(historialCambioService, never()).registrar(any(), any(), any(), any(), any(), any());
    }

    @Test
    void crear_deberiaLanzarExcepcionCuandoNombreSupera80Caracteres() {

        crearDebitoRequest.setNombre("a".repeat(81));
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);

        DatosCuentaInvalidosException ex = assertThrows(DatosCuentaInvalidosException.class,
                () -> cuentaService.crear(crearDebitoRequest));

        assertEquals("El nombre no puede superar los 80 caracteres", ex.getMessage());
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void crear_deberiaLanzarExcepcionCuandoTipoEsNulo() {

        crearDebitoRequest.setTipo(null);
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);

        DatosCuentaInvalidosException ex = assertThrows(DatosCuentaInvalidosException.class,
                () -> cuentaService.crear(crearDebitoRequest));

        assertEquals("El tipo de cuenta es obligatorio", ex.getMessage());
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void crear_deberiaLanzarExcepcionCuandoCuentaCreditoNoTieneLimite() {

        crearCreditoRequest.setLimiteCredito(null);
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);

        DatosCuentaInvalidosException ex = assertThrows(DatosCuentaInvalidosException.class,
                () -> cuentaService.crear(crearCreditoRequest));

        assertEquals("El límite de crédito es obligatorio", ex.getMessage());
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void crear_deberiaLanzarExcepcionCuandoLimiteCreditoNoEsMayorQueCero() {

        crearCreditoRequest.setLimiteCredito(BigDecimal.ZERO);
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);

        DatosCuentaInvalidosException ex = assertThrows(DatosCuentaInvalidosException.class,
                () -> cuentaService.crear(crearCreditoRequest));

        assertEquals("El límite de crédito debe ser mayor que cero", ex.getMessage());
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void crear_deberiaLanzarExcepcionCuandoDeudaSuperaLimiteCredito() {

        crearCreditoRequest.setDeudaActual(new BigDecimal("6000.00"));
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);

        DatosCuentaInvalidosException ex = assertThrows(DatosCuentaInvalidosException.class,
                () -> cuentaService.crear(crearCreditoRequest));

        assertEquals("La deuda actual no puede superar el límite de crédito", ex.getMessage());
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void crear_deberiaLanzarExcepcionCuandoCuentaCreditoTieneSaldoInicial() {

        crearCreditoRequest.setSaldoInicial(new BigDecimal("100.00"));
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);

        DatosCuentaInvalidosException ex = assertThrows(DatosCuentaInvalidosException.class,
                () -> cuentaService.crear(crearCreditoRequest));

        assertEquals("Una cuenta de crédito no utiliza saldo inicial", ex.getMessage());
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void crear_deberiaLanzarExcepcionCuandoCuentaNoCreditoTieneLimiteCredito() {

        crearDebitoRequest.setLimiteCredito(new BigDecimal("1000.00"));
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);

        DatosCuentaInvalidosException ex = assertThrows(DatosCuentaInvalidosException.class,
                () -> cuentaService.crear(crearDebitoRequest));

        assertEquals("Solo las cuentas de crédito utilizan límite y deuda", ex.getMessage());
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void crear_deberiaLanzarExcepcionCuandoCuentaNoCreditoNoTieneSaldoInicial() {

        crearDebitoRequest.setSaldoInicial(null);
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);

        DatosCuentaInvalidosException ex = assertThrows(DatosCuentaInvalidosException.class,
                () -> cuentaService.crear(crearDebitoRequest));

        assertEquals("El saldo inicial es obligatorio", ex.getMessage());
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void crear_deberiaLanzarExcepcionCuandoImporteEsNegativo() {

        crearDebitoRequest.setSaldoInicial(new BigDecimal("-1.00"));
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);

        DatosCuentaInvalidosException ex = assertThrows(DatosCuentaInvalidosException.class,
                () -> cuentaService.crear(crearDebitoRequest));

        assertEquals("Los importes no pueden ser negativos", ex.getMessage());
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void crear_deberiaLanzarExcepcionCuandoImporteTieneMasDeDosDecimales() {

        crearDebitoRequest.setSaldoInicial(new BigDecimal("10.999"));
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);

        DatosCuentaInvalidosException ex = assertThrows(DatosCuentaInvalidosException.class,
                () -> cuentaService.crear(crearDebitoRequest));

        assertEquals("Los importes no pueden tener más de dos decimales", ex.getMessage());
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void obtener_deberiaLanzarExcepcionCuandoCuentaNoExiste() {

        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(cuentaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(cuentaId, usuarioId))
                .thenReturn(Optional.empty());

        assertThrows(CuentaNoEncontradaException.class, () -> cuentaService.obtener(cuentaId));

        verify(cuentaMapper, never()).toResponse(any());
    }

    @Test
    void actualizar_deberiaLanzarExcepcionCuandoCuentaNoExiste() {

        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(cuentaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(cuentaId, usuarioId))
                .thenReturn(Optional.empty());

        assertThrows(CuentaNoEncontradaException.class, () -> cuentaService.actualizar(cuentaId, actualizarRequest));

        verify(cuentaRepository, never()).save(any());
        verify(historialCambioService, never()).registrar(any(), any(), any(), any(), any(), any());
    }

    @Test
    void actualizar_deberiaLanzarExcepcionCuandoCuentaCreditoNoTieneLimite() {

        actualizarRequest.setLimiteCredito(null);
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(cuentaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(cuentaId, usuarioId))
                .thenReturn(Optional.of(cuentaCredito));

        DatosCuentaInvalidosException ex = assertThrows(DatosCuentaInvalidosException.class,
                () -> cuentaService.actualizar(cuentaId, actualizarRequest));

        assertEquals("El límite de crédito es obligatorio", ex.getMessage());
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void actualizar_deberiaLanzarExcepcionCuandoNuevoLimiteEsMenorOIgualACero() {

        actualizarRequest.setLimiteCredito(new BigDecimal("0.00"));
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(cuentaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(cuentaId, usuarioId))
                .thenReturn(Optional.of(cuentaCredito));

        DatosCuentaInvalidosException ex = assertThrows(DatosCuentaInvalidosException.class,
                () -> cuentaService.actualizar(cuentaId, actualizarRequest));

        assertEquals("El límite de crédito debe ser mayor que cero", ex.getMessage());
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void actualizar_deberiaLanzarExcepcionCuandoNuevoLimiteEsInferiorADeudaActual() {

        actualizarRequest.setLimiteCredito(new BigDecimal("500.00"));
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(cuentaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(cuentaId, usuarioId))
                .thenReturn(Optional.of(cuentaCredito));

        DatosCuentaInvalidosException ex = assertThrows(DatosCuentaInvalidosException.class,
                () -> cuentaService.actualizar(cuentaId, actualizarRequest));

        assertEquals("El límite de crédito no puede ser inferior a la deuda actual", ex.getMessage());
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void actualizar_deberiaLanzarExcepcionCuandoCuentaNoCreditoRecibeLimite() {

        actualizarRequest.setLimiteCredito(new BigDecimal("1000.00"));
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(cuentaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(cuentaId, usuarioId))
                .thenReturn(Optional.of(cuentaDebito));

        DatosCuentaInvalidosException ex = assertThrows(DatosCuentaInvalidosException.class,
                () -> cuentaService.actualizar(cuentaId, actualizarRequest));

        assertEquals("Las cuentas que no son de crédito no tienen límite de crédito", ex.getMessage());
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void eliminar_deberiaLanzarExcepcionCuandoCuentaNoExiste() {
        
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(cuentaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(cuentaId, usuarioId))
                .thenReturn(Optional.empty());

        assertThrows(CuentaNoEncontradaException.class, () -> cuentaService.eliminar(cuentaId));

        verify(movimientoRepository, never()).existeMovimientoAsociado(any());
        verify(cuentaRepository, never()).save(any());
        verify(historialCambioService, never()).registrar(any(), any(), any(), any(), any(), any());
    }

    @Test
    void eliminar_deberiaLanzarExcepcionCuandoCuentaTieneMovimientos() {
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(cuentaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(cuentaId, usuarioId))
                .thenReturn(Optional.of(cuentaDebito));
        when(movimientoRepository.existeMovimientoAsociado(cuentaId)).thenReturn(true);

        assertThrows(CuentaConMovimientosException.class, () -> cuentaService.eliminar(cuentaId));

        verify(cuentaRepository, never()).save(any());
        verify(historialCambioService, never()).registrar(any(), any(), any(), any(), any(), any());
    }
}
