package com.aldo.finance_service.service.Implementaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aldo.finance_service.dto.historial.HistorialCambioResponse;
import com.aldo.finance_service.entity.HistorialCambio;
import com.aldo.finance_service.enums.TipoEntidadHistorial;
import com.aldo.finance_service.enums.TipoOperacionHistorial;
import com.aldo.finance_service.mapper.HistorialCambioMapper;
import com.aldo.finance_service.repository.HistorialCambioRepository;
import com.aldo.finance_service.security.CurrentUserService;
import com.aldo.finance_service.service.implementaciones.HistorialCambioServiceImpl;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
public class HistorialCambioServiceImplTest {

    @Mock
    private HistorialCambioRepository historialCambioRepository;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private HistorialCambioMapper historialCambioMapper;

    @InjectMocks
    private HistorialCambioServiceImpl historialCambioService;

    private UUID usuarioId;
    private UUID entidadId;
    private HistorialCambio historialCambio;
    private HistorialCambioResponse historialCambioResponse;

    @BeforeEach
    void setUp() {
        usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        entidadId = UUID.fromString("22222222-2222-2222-2222-222222222222");

        historialCambio = HistorialCambio.builder()
                .id(UUID.fromString("33333333-3333-3333-3333-333333333333"))
                .usuarioId(usuarioId)
                .entidad(TipoEntidadHistorial.CUENTA)
                .entidadId(entidadId)
                .operacion(TipoOperacionHistorial.CREACION)
                .datosAnteriores(null)
                .datosNuevos("{\"nombre\":\"Cuenta Nómina\"}")
                .fechaCambio(Instant.parse("2026-01-01T00:00:00Z"))
                .build();

        historialCambioResponse = HistorialCambioResponse.builder()
                .id(historialCambio.getId())
                .entidad(TipoEntidadHistorial.CUENTA)
                .entidadId(entidadId)
                .operacion(TipoOperacionHistorial.CREACION)
                .datosAnteriores(null)
                .datosNuevos("{\"nombre\":\"Cuenta Nómina\"}")
                .fechaCambio(historialCambio.getFechaCambio())
                .build();
    }

    //happy path

    @Test
    void registrar_deberiaGuardarHistorialConDatosSerializados() {

        Map<String, Object> datosAnteriores = Map.of("nombre", "Antes");
        Map<String, Object> datosNuevos = Map.of("nombre", "Después");

        when(objectMapper.writeValueAsString(datosAnteriores)).thenReturn("{\"nombre\":\"Antes\"}");
        when(objectMapper.writeValueAsString(datosNuevos)).thenReturn("{\"nombre\":\"Después\"}");
        when(historialCambioRepository.save(any(HistorialCambio.class))).thenAnswer(invocation -> invocation.getArgument(0));

        historialCambioService.registrar(
                usuarioId,
                TipoEntidadHistorial.CUENTA,
                entidadId,
                TipoOperacionHistorial.EDICION,
                datosAnteriores,
                datosNuevos);

        ArgumentCaptor<HistorialCambio> historialCaptor = ArgumentCaptor.forClass(HistorialCambio.class);
        verify(historialCambioRepository).save(historialCaptor.capture());
        HistorialCambio guardado = historialCaptor.getValue();
        assertEquals(usuarioId, guardado.getUsuarioId());
        assertEquals(TipoEntidadHistorial.CUENTA, guardado.getEntidad());
        assertEquals(entidadId, guardado.getEntidadId());
        assertEquals(TipoOperacionHistorial.EDICION, guardado.getOperacion());
        assertEquals("{\"nombre\":\"Antes\"}", guardado.getDatosAnteriores());
        assertEquals("{\"nombre\":\"Después\"}", guardado.getDatosNuevos());
        assertNotNull(guardado.getFechaCambio());
    }

    @Test
    void registrar_deberiaGuardarHistorialConDatosNulosSinSerializar() {

        when(historialCambioRepository.save(any(HistorialCambio.class))).thenAnswer(invocation -> invocation.getArgument(0));

        historialCambioService.registrar(
                usuarioId,
                TipoEntidadHistorial.CUENTA,
                entidadId,
                TipoOperacionHistorial.ELIMINACION,
                null,
                null);

        ArgumentCaptor<HistorialCambio> historialCaptor = ArgumentCaptor.forClass(HistorialCambio.class);
        verify(historialCambioRepository).save(historialCaptor.capture());
        HistorialCambio guardado = historialCaptor.getValue();
        assertNull(guardado.getDatosAnteriores());
        assertNull(guardado.getDatosNuevos());
        verify(objectMapper, never()).writeValueAsString(any());
    }

    @Test
    void listar_deberiaRetornarHistorialDelUsuarioActual() {

        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(historialCambioRepository.findAllByUsuarioIdOrderByFechaCambioDesc(usuarioId))
                .thenReturn(List.of(historialCambio));
        when(historialCambioMapper.toResponse(historialCambio)).thenReturn(historialCambioResponse);

        List<HistorialCambioResponse> response = historialCambioService.listar();

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals(historialCambioResponse, response.get(0));
        verify(currentUserService).obtenerUsuarioId();
        verify(historialCambioRepository).findAllByUsuarioIdOrderByFechaCambioDesc(usuarioId);
        verify(historialCambioMapper).toResponse(historialCambio);
    }

    @Test
    void listarPorEntidad_deberiaRetornarHistorialFiltradoPorEntidad() {

        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(historialCambioRepository.findAllByUsuarioIdAndEntidadAndEntidadIdOrderByFechaCambioDesc(
                usuarioId, TipoEntidadHistorial.CUENTA, entidadId)).thenReturn(List.of(historialCambio));
        when(historialCambioMapper.toResponse(historialCambio)).thenReturn(historialCambioResponse);

        List<HistorialCambioResponse> response = historialCambioService.listarPorEntidad(
                TipoEntidadHistorial.CUENTA, entidadId);

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals(historialCambioResponse, response.get(0));
        verify(historialCambioRepository).findAllByUsuarioIdAndEntidadAndEntidadIdOrderByFechaCambioDesc(
                usuarioId, TipoEntidadHistorial.CUENTA, entidadId);
    }

    //error path

    @Test
    void registrar_deberiaLanzarIllegalStateExceptionCuandoFallaLaSerializacion() {

        Map<String, Object> datosNuevos = Map.of("nombre", "Cuenta");
        JacksonException jacksonException = org.mockito.Mockito.mock(JacksonException.class);

        when(objectMapper.writeValueAsString(datosNuevos)).thenThrow(jacksonException);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> historialCambioService.registrar(
                        usuarioId,
                        TipoEntidadHistorial.CUENTA,
                        entidadId,
                        TipoOperacionHistorial.CREACION,
                        null,
                        datosNuevos));

        assertEquals("No fue posible registrar los datos del historial", ex.getMessage());
        assertEquals(jacksonException, ex.getCause());
        verify(historialCambioRepository, never()).save(any());
    }

    @Test
    void listar_deberiaRetornarListaVaciaCuandoNoHayHistorial() {
        
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(historialCambioRepository.findAllByUsuarioIdOrderByFechaCambioDesc(usuarioId)).thenReturn(List.of());

        List<HistorialCambioResponse> response = historialCambioService.listar();

        assertNotNull(response);
        assertTrue(response.isEmpty());
        verify(historialCambioMapper, never()).toResponse(any());
    }

    @Test
    void listarPorEntidad_deberiaRetornarListaVaciaCuandoNoHayHistorial() {
        
        when(currentUserService.obtenerUsuarioId()).thenReturn(usuarioId);
        when(historialCambioRepository.findAllByUsuarioIdAndEntidadAndEntidadIdOrderByFechaCambioDesc(
                usuarioId, TipoEntidadHistorial.CUENTA, entidadId)).thenReturn(List.of());

        List<HistorialCambioResponse> response = historialCambioService.listarPorEntidad(
                TipoEntidadHistorial.CUENTA, entidadId);

        assertNotNull(response);
        assertTrue(response.isEmpty());
        verify(historialCambioMapper, never()).toResponse(any());
    }
}
