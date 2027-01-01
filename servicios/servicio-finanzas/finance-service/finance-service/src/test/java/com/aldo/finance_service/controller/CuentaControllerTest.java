package com.aldo.finance_service.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.aldo.finance_service.dto.ActualizarCuentaRequest;
import com.aldo.finance_service.dto.CrearCuentaRequest;
import com.aldo.finance_service.dto.CuentaResponse;
import com.aldo.finance_service.enums.TipoCuenta;
import com.aldo.finance_service.exception.CuentaConMovimientosException;
import com.aldo.finance_service.exception.CuentaNoEncontradaException;
import com.aldo.finance_service.exception.DatosCuentaInvalidosException;
import com.aldo.finance_service.security.CustomAccessDeniedHandler;
import com.aldo.finance_service.security.CustomAuthenticationEntryPoint;
import com.aldo.finance_service.security.JwtService;
import com.aldo.finance_service.security.SecurityConfig;
import com.aldo.finance_service.service.interfaces.CuentaService;

import tools.jackson.databind.ObjectMapper;

@WebMvcTest(CuentaController.class)
@Import({ SecurityConfig.class, CustomAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class })
public class CuentaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CuentaService cuentaService;

    @MockitoBean
    private JwtService jwtService;

    private UUID cuentaId;
    private CrearCuentaRequest crearCuentaRequest;
    private ActualizarCuentaRequest actualizarCuentaRequest;
    private CuentaResponse cuentaResponse;

    @BeforeEach
    void setUp() {
        cuentaId = UUID.fromString("22222222-2222-2222-2222-222222222222");

        crearCuentaRequest = new CrearCuentaRequest();
        crearCuentaRequest.setNombre("Cuenta Nómina");
        crearCuentaRequest.setTipo(TipoCuenta.DEBITO);
        crearCuentaRequest.setSaldoInicial(new BigDecimal("1500.50"));

        actualizarCuentaRequest = new ActualizarCuentaRequest();
        actualizarCuentaRequest.setNombre("Cuenta Actualizada");

        cuentaResponse = CuentaResponse.builder()
                .id(cuentaId)
                .nombre("Cuenta Nómina")
                .tipo(TipoCuenta.DEBITO)
                .saldoInicial(new BigDecimal("1500.50"))
                .saldoActual(new BigDecimal("1500.50"))
                .limiteCredito(null)
                .deudaActual(null)
                .disponible(new BigDecimal("1500.50"))
                .fechaCreacion(Instant.parse("2026-01-01T00:00:00Z"))
                .fechaActualizacion(Instant.parse("2026-01-01T00:00:00Z"))
                .build();
    }

    //happy path

    @Test
    @WithMockUser(roles = "USER")
    void crear_deberiaRetornar201CuandoLaSolicitudEsValida() throws Exception {

        when(cuentaService.crear(any(CrearCuentaRequest.class))).thenReturn(cuentaResponse);

        mockMvc.perform(
            post("/cuentas")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(crearCuentaRequest))
        )
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(cuentaId.toString()))
        .andExpect(jsonPath("$.nombre").value("Cuenta Nómina"))
        .andExpect(jsonPath("$.tipo").value("DEBITO"))
        .andExpect(jsonPath("$.saldoInicial").value(1500.50))
        .andExpect(jsonPath("$.saldoActual").value(1500.50))
        .andExpect(jsonPath("$.disponible").value(1500.50));

        verify(cuentaService).crear(any(CrearCuentaRequest.class));
    }

    @Test
    @WithMockUser(roles = "USER")
    void listar_deberiaRetornar200ConLasCuentasDelUsuario() throws Exception {

        when(cuentaService.listar()).thenReturn(List.of(cuentaResponse));

        mockMvc.perform(
            get("/cuentas")
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].id").value(cuentaId.toString()))
        .andExpect(jsonPath("$[0].nombre").value("Cuenta Nómina"));

        verify(cuentaService).listar();
    }

    @Test
    @WithMockUser(roles = "USER")
    void obtener_deberiaRetornar200CuandoLaCuentaExiste() throws Exception {

        when(cuentaService.obtener(cuentaId)).thenReturn(cuentaResponse);

        mockMvc.perform(
            get("/cuentas/{cuentaId}", cuentaId)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(cuentaId.toString()))
        .andExpect(jsonPath("$.nombre").value("Cuenta Nómina"))
        .andExpect(jsonPath("$.tipo").value("DEBITO"));

        verify(cuentaService).obtener(cuentaId);
    }

    @Test
    @WithMockUser(roles = "USER")
    void actualizar_deberiaRetornar200CuandoLaSolicitudEsValida() throws Exception {

        CuentaResponse respuestaActualizada = CuentaResponse.builder()
                .id(cuentaId)
                .nombre("Cuenta Actualizada")
                .tipo(TipoCuenta.DEBITO)
                .saldoInicial(new BigDecimal("1500.50"))
                .saldoActual(new BigDecimal("1500.50"))
                .disponible(new BigDecimal("1500.50"))
                .build();

        when(cuentaService.actualizar(eq(cuentaId), any(ActualizarCuentaRequest.class))).thenReturn(respuestaActualizada);

        mockMvc.perform(
            put("/cuentas/{cuentaId}", cuentaId)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(actualizarCuentaRequest))
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(cuentaId.toString()))
        .andExpect(jsonPath("$.nombre").value("Cuenta Actualizada"));

        verify(cuentaService).actualizar(eq(cuentaId), any(ActualizarCuentaRequest.class));
    }

    @Test
    @WithMockUser(roles = "USER")
    void eliminar_deberiaRetornar204CuandoLaCuentaSeElimina() throws Exception {

        doNothing().when(cuentaService).eliminar(cuentaId);

        mockMvc.perform(
            delete("/cuentas/{cuentaId}", cuentaId)
            .with(csrf())
        )
        .andExpect(status().isNoContent());

        verify(cuentaService).eliminar(cuentaId);
    }

    //error path

    @Test
    @WithMockUser(roles = "USER")
    void crear_deberiaRetornar400CuandoLosDatosNoSonValidos() throws Exception {

        crearCuentaRequest.setNombre("");
        crearCuentaRequest.setTipo(null);

        mockMvc.perform(
            post("/cuentas")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(crearCuentaRequest))
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.message").value("Error de validación"))
        .andExpect(jsonPath("$.errors").isArray());

        verify(cuentaService, never()).crear(any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void crear_deberiaRetornar400CuandoElServicioRechazaLosDatos() throws Exception {

        when(cuentaService.crear(any(CrearCuentaRequest.class)))
                .thenThrow(new DatosCuentaInvalidosException("El saldo inicial es obligatorio"));

        mockMvc.perform(
            post("/cuentas")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(crearCuentaRequest))
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.message").value("Datos de la cuenta inválidos"))
        .andExpect(jsonPath("$.errors[0]").value("El saldo inicial es obligatorio"));
    }

    @Test
    void crear_deberiaRetornar401CuandoNoEstaAutenticado() throws Exception {

        mockMvc.perform(
            post("/cuentas")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(crearCuentaRequest))
        )
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.message").value("No autenticado"));

        verify(cuentaService, never()).crear(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void crear_deberiaRetornar403CuandoElRolNoEstaAutorizado() throws Exception {

        mockMvc.perform(
            post("/cuentas")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(crearCuentaRequest))
        )
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.message").value("Acceso denegado"));

        verify(cuentaService, never()).crear(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void listar_deberiaRetornar403CuandoElRolNoEstaAutorizado() throws Exception {

        mockMvc.perform(
            get("/cuentas")
        )
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.message").value("Acceso denegado"));

        verify(cuentaService, never()).listar();
    }

    @Test
    void listar_deberiaRetornar401CuandoNoEstaAutenticado() throws Exception {

        mockMvc.perform(
            get("/cuentas")
        )
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.message").value("No autenticado"));

        verify(cuentaService, never()).listar();
    }

    @Test
    @WithMockUser(roles = "USER")
    void obtener_deberiaRetornar404CuandoLaCuentaNoExiste() throws Exception {

        when(cuentaService.obtener(cuentaId)).thenThrow(new CuentaNoEncontradaException());

        mockMvc.perform(
            get("/cuentas/{cuentaId}", cuentaId)
        )
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.message").value("Cuenta no encontrada"))
        .andExpect(jsonPath("$.errors[0]").value("Cuenta no encontrada"));
    }

    @Test
    void obtener_deberiaRetornar401CuandoNoEstaAutenticado() throws Exception {

        mockMvc.perform(
            get("/cuentas/{cuentaId}", cuentaId)
        )
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.message").value("No autenticado"));

        verify(cuentaService, never()).obtener(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void obtener_deberiaRetornar403CuandoElRolNoEstaAutorizado() throws Exception {

        mockMvc.perform(
            get("/cuentas/{cuentaId}", cuentaId)
        )
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.message").value("Acceso denegado"));

        verify(cuentaService, never()).obtener(any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void actualizar_deberiaRetornar400CuandoLosDatosNoSonValidos() throws Exception {

        actualizarCuentaRequest.setNombre(" ");

        mockMvc.perform(
            put("/cuentas/{cuentaId}", cuentaId)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(actualizarCuentaRequest))
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.message").value("Error de validación"))
        .andExpect(jsonPath("$.errors").isArray());

        verify(cuentaService, never()).actualizar(any(), any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void actualizar_deberiaRetornar404CuandoLaCuentaNoExiste() throws Exception {

        when(cuentaService.actualizar(eq(cuentaId), any(ActualizarCuentaRequest.class)))
                .thenThrow(new CuentaNoEncontradaException());

        mockMvc.perform(
            put("/cuentas/{cuentaId}", cuentaId)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(actualizarCuentaRequest))
        )
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.message").value("Cuenta no encontrada"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void actualizar_deberiaRetornar400CuandoElServicioRechazaLosDatos() throws Exception {

        when(cuentaService.actualizar(eq(cuentaId), any(ActualizarCuentaRequest.class)))
                .thenThrow(new DatosCuentaInvalidosException("Las cuentas que no son de crédito no tienen límite de crédito"));

        mockMvc.perform(
            put("/cuentas/{cuentaId}", cuentaId)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(actualizarCuentaRequest))
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.message").value("Datos de la cuenta inválidos"));
    }

    @Test
    void actualizar_deberiaRetornar401CuandoNoEstaAutenticado() throws Exception {

        mockMvc.perform(
            put("/cuentas/{cuentaId}", cuentaId)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(actualizarCuentaRequest))
        )
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.message").value("No autenticado"));

        verify(cuentaService, never()).actualizar(any(), any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void actualizar_deberiaRetornar403CuandoElRolNoEstaAutorizado() throws Exception {

        mockMvc.perform(
            put("/cuentas/{cuentaId}", cuentaId)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(actualizarCuentaRequest))
        )
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.message").value("Acceso denegado"));

        verify(cuentaService, never()).actualizar(any(), any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void eliminar_deberiaRetornar404CuandoLaCuentaNoExiste() throws Exception {

        doThrow(new CuentaNoEncontradaException()).when(cuentaService).eliminar(cuentaId);

        mockMvc.perform(
            delete("/cuentas/{cuentaId}", cuentaId)
            .with(csrf())
        )
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.message").value("Cuenta no encontrada"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void eliminar_deberiaRetornar409CuandoLaCuentaTieneMovimientos() throws Exception {

        doThrow(new CuentaConMovimientosException()).when(cuentaService).eliminar(cuentaId);

        mockMvc.perform(
            delete("/cuentas/{cuentaId}", cuentaId)
            .with(csrf())
        )
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.status").value(409))
        .andExpect(jsonPath("$.message").value("Cuenta con movimientos"))
        .andExpect(jsonPath("$.errors[0]").value("No se puede eliminar una cuenta que tiene movimientos asociados"));
    }

    @Test
    void eliminar_deberiaRetornar401CuandoNoEstaAutenticado() throws Exception {

        mockMvc.perform(
            delete("/cuentas/{cuentaId}", cuentaId)
            .with(csrf())
        )
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.message").value("No autenticado"));

        verify(cuentaService, never()).eliminar(any());
    }
    
    @Test
    @WithMockUser(roles = "ADMIN")
    void eliminar_deberiaRetornar403CuandoElRolNoEstaAutorizado() throws Exception {

        mockMvc.perform(
            delete("/cuentas/{cuentaId}", cuentaId)
            .with(csrf())
        )
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.message").value("Acceso denegado"));

        verify(cuentaService, never()).eliminar(any());
    }
    
}