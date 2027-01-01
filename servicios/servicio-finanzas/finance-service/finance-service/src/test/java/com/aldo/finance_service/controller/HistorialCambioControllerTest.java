package com.aldo.finance_service.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.aldo.finance_service.dto.historial.HistorialCambioResponse;
import com.aldo.finance_service.enums.TipoEntidadHistorial;
import com.aldo.finance_service.enums.TipoOperacionHistorial;
import com.aldo.finance_service.security.CustomAccessDeniedHandler;
import com.aldo.finance_service.security.CustomAuthenticationEntryPoint;
import com.aldo.finance_service.security.JwtService;
import com.aldo.finance_service.security.SecurityConfig;
import com.aldo.finance_service.service.interfaces.HistorialCambioService;

@WebMvcTest(HistorialCambioController.class)
@Import({ SecurityConfig.class, CustomAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class })
public class HistorialCambioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HistorialCambioService historialCambioService;

    @MockitoBean
    private JwtService jwtService;

    private UUID entidadId;
    private HistorialCambioResponse historialCambioResponse;

    @BeforeEach
    void setUp() {
        entidadId = UUID.fromString("22222222-2222-2222-2222-222222222222");

        historialCambioResponse = HistorialCambioResponse.builder()
                .id(UUID.fromString("33333333-3333-3333-3333-333333333333"))
                .entidad(TipoEntidadHistorial.CUENTA)
                .entidadId(entidadId)
                .operacion(TipoOperacionHistorial.CREACION)
                .datosAnteriores(null)
                .datosNuevos("{\"nombre\":\"Cuenta Nómina\"}")
                .fechaCambio(Instant.parse("2026-01-01T00:00:00Z"))
                .build();
    }

    //happy path

    @Test
    @WithMockUser(roles = "USER")
    void listar_deberiaRetornar200ConElHistorialDelUsuario() throws Exception {

        when(historialCambioService.listar()).thenReturn(List.of(historialCambioResponse));

        mockMvc.perform(
            get("/historial")
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].id").value(historialCambioResponse.getId().toString()))
        .andExpect(jsonPath("$[0].entidad").value("CUENTA"))
        .andExpect(jsonPath("$[0].entidadId").value(entidadId.toString()))
        .andExpect(jsonPath("$[0].operacion").value("CREACION"))
        .andExpect(jsonPath("$[0].datosNuevos").value("{\"nombre\":\"Cuenta Nómina\"}"));

        verify(historialCambioService).listar();
    }

    @Test
    @WithMockUser(roles = "USER")
    void listarPorEntidad_deberiaRetornar200ConElHistorialDeLaEntidad() throws Exception {

        when(historialCambioService.listarPorEntidad(TipoEntidadHistorial.CUENTA, entidadId))
                .thenReturn(List.of(historialCambioResponse));

        mockMvc.perform(
            get("/historial/{entidad}/{entidadId}", "CUENTA", entidadId)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].entidad").value("CUENTA"))
        .andExpect(jsonPath("$[0].entidadId").value(entidadId.toString()));

        verify(historialCambioService).listarPorEntidad(TipoEntidadHistorial.CUENTA, entidadId);
    }

    //error path

    @Test
    void listar_deberiaRetornar401CuandoNoEstaAutenticado() throws Exception {

        mockMvc.perform(
            get("/historial")
        )
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.message").value("No autenticado"));

        verify(historialCambioService, never()).listar();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void listar_deberiaRetornar403CuandoElRolNoEstaAutorizado() throws Exception {

        mockMvc.perform(
            get("/historial")
        )
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.message").value("Acceso denegado"));

        verify(historialCambioService, never()).listar();
    }

    @Test
    void listarPorEntidad_deberiaRetornar401CuandoNoEstaAutenticado() throws Exception {

        mockMvc.perform(
            get("/historial/{entidad}/{entidadId}", "CUENTA", entidadId)
        )
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.message").value("No autenticado"));

        verify(historialCambioService, never()).listarPorEntidad(any(), any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void listarPorEntidad_deberiaRetornar403CuandoElRolNoEstaAutorizado() throws Exception {

        mockMvc.perform(
            get("/historial/{entidad}/{entidadId}", "CUENTA", entidadId)
        )
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.message").value("Acceso denegado"));

        verify(historialCambioService, never()).listarPorEntidad(any(), any());
    }
}
