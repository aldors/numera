package com.aldo.auth_service.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.aldo.auth_service.dtos.auth.LoginRequest;
import com.aldo.auth_service.dtos.auth.LoginResponse;
import com.aldo.auth_service.dtos.auth.LogoutRequest;
import com.aldo.auth_service.dtos.auth.MeResponse;
import com.aldo.auth_service.dtos.auth.RefreshTokenRequest;
import com.aldo.auth_service.dtos.auth.RegistroRequest;
import com.aldo.auth_service.dtos.auth.RegistroResponse;
import com.aldo.auth_service.exception.EmailExistenteException;
import com.aldo.auth_service.exception.RefreshTokenExpiradoException;
import com.aldo.auth_service.exception.RefreshTokenNoEncontradoException;
import com.aldo.auth_service.exception.RefreshTokenNoValidoException;
import com.aldo.auth_service.exception.UsuarioNoEncontradoException;
import com.aldo.auth_service.security.CustomAccessDeniedHandler;
import com.aldo.auth_service.security.CustomAuthenticationEntryPoint;
import com.aldo.auth_service.security.CustomUserDetailsService;
import com.aldo.auth_service.security.JwtService;
import com.aldo.auth_service.security.SecurityConfig;
import com.aldo.auth_service.service.Interfaces.AuthService;

import tools.jackson.databind.ObjectMapper;

@WebMvcTest(AuthController.class)
@Import({ SecurityConfig.class, CustomAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class })
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    private RegistroRequest registroRequest;
    private RegistroResponse registroResponse;
    private LoginRequest loginRequest;
    private LoginResponse loginResponse;
    private RefreshTokenRequest refreshTokenRequest;
    private LogoutRequest logoutRequest;
    private MeResponse meResponse;

    private final String accessToken = "access-token-generado";
    private final String refreshToken = "refresh-token-generado";

    @BeforeEach
    void setUp() {
        registroRequest = new RegistroRequest();
        registroRequest.setNombre("Aldo");
        registroRequest.setApellido("Perez");
        registroRequest.setEmail("aldo@test.com");
        registroRequest.setPassword("Password123");

        registroResponse = new RegistroResponse("Aldo", "Perez", "aldo@test.com", "USER");

        loginRequest = new LoginRequest();
        loginRequest.setEmail("aldo@test.com");
        loginRequest.setPassword("Password123");

        loginResponse = new LoginResponse(accessToken, refreshToken);

        refreshTokenRequest = new RefreshTokenRequest();
        refreshTokenRequest.setRefreshToken(refreshToken);

        logoutRequest = new LogoutRequest();
        logoutRequest.setRefreshToken(refreshToken);

        meResponse = new MeResponse(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                "Aldo",
                "aldo@test.com",
                "ACTIVO",
                "USER"
        );
    }

    //happy path

    @Test
    @WithMockUser(roles = "USER")
    void registro_deberiaRetornar201CuandoElRegistroEsValido() throws Exception {

        when(authService.registro(any(RegistroRequest.class))).thenReturn(registroResponse);

        mockMvc.perform(
            post("/auth/registro")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(registroRequest))
        )
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.nombre").value("Aldo"))
        .andExpect(jsonPath("$.apellido").value("Perez"))
        .andExpect(jsonPath("$.email").value("aldo@test.com"))
        .andExpect(jsonPath("$.rol").value("USER"));

        verify(authService).registro(any(RegistroRequest.class));
    }

    @Test
    @WithMockUser(roles = "USER")
    void login_deberiaRetornar200ConLosTokens() throws Exception {

        when(authService.login(any(LoginRequest.class))).thenReturn(loginResponse);

        mockMvc.perform(
            post("/auth/login")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(loginRequest))
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").value(accessToken))
        .andExpect(jsonPath("$.refreshToken").value(refreshToken));

        verify(authService).login(any(LoginRequest.class));
    }

    @Test
    @WithMockUser(roles = "USER")
    void refreshToken_deberiaRetornar200ConNuevoAccessToken() throws Exception {

        when(authService.refreshToken(any(RefreshTokenRequest.class))).thenReturn(loginResponse);

        mockMvc.perform(
            post("/auth/refresh-token")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(refreshTokenRequest))
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").value(accessToken))
        .andExpect(jsonPath("$.refreshToken").value(refreshToken));

        verify(authService).refreshToken(any(RefreshTokenRequest.class));
    }

    @Test
    @WithMockUser(roles = "USER")
    void logout_deberiaRetornar200CuandoElTokenEsValido() throws Exception {

        when(authService.logout(any(LogoutRequest.class))).thenReturn("Sesión cerrada correctamente");

        mockMvc.perform(post("/auth/logout")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(logoutRequest))
            )
            .andExpect(status().isOk());

        verify(authService).logout(any(LogoutRequest.class));
    }

    @Test
    @WithMockUser(roles = "USER")
    void me_deberiaRetornar200ConLosDatosDelUsuario() throws Exception {

        when(authService.me()).thenReturn(meResponse);

        mockMvc.perform(
            get("/auth/me")
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(meResponse.getId().toString()))
        .andExpect(jsonPath("$.nombre").value("Aldo"))
        .andExpect(jsonPath("$.email").value("aldo@test.com"))
        .andExpect(jsonPath("$.estado").value("ACTIVO"))
        .andExpect(jsonPath("$.rol").value("USER"));

        verify(authService).me();
    }

    //error path

    @Test
    @WithMockUser(roles = "USER")
    void registro_deberiaRetornar400CuandoLosDatosNoSonValidos() throws Exception {

        registroRequest.setEmail("correo-invalido");
        registroRequest.setPassword("123");

        mockMvc.perform(
            post("/auth/registro")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(registroRequest))
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.errors").isArray());

        verify(authService, never()).registro(any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void registro_deberiaRetornar409CuandoElEmailYaExiste() throws Exception {

        when(authService.registro(any(RegistroRequest.class))).thenThrow(new EmailExistenteException());

        mockMvc.perform(
            post("/auth/registro")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(registroRequest))
        )
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.status").value(409))
        .andExpect(jsonPath("$.message").value("Email en uso por otro usuario"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void login_deberiaRetornar400CuandoLosDatosNoSonValidos() throws Exception {

        loginRequest.setEmail("correo-invalido");
        loginRequest.setPassword("123");

        mockMvc.perform(
            post("/auth/login")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(loginRequest))
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.errors").isArray());

        verify(authService, never()).login(any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void login_deberiaRetornar401CuandoLasCredencialesSonIncorrectas() throws Exception {

        when(authService.login(any(LoginRequest.class))).thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(
            post("/auth/login")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(loginRequest))
        )
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.message").value("Credenciales incorrectas"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void login_deberiaRetornar403CuandoLaCuentaEstaDesactivada() throws Exception {

        when(authService.login(any(LoginRequest.class))).thenThrow(new DisabledException("Cuenta desactivada"));

        mockMvc.perform(
            post("/auth/login")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(loginRequest))
        )
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.message").value("Cuenta desactivada"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void refreshToken_deberiaRetornar400CuandoElTokenEstaVacio() throws Exception {

        refreshTokenRequest.setRefreshToken("");

        mockMvc.perform(
            post("/auth/refresh-token")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(refreshTokenRequest))
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400));

        verify(authService, never()).refreshToken(any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void refreshToken_deberiaRetornar401CuandoElTokenNoExiste() throws Exception {

        when(authService.refreshToken(any(RefreshTokenRequest.class))).thenThrow(new RefreshTokenNoEncontradoException());

        mockMvc.perform(
            post("/auth/refresh-token")  
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(refreshTokenRequest))
        )
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.message").value("Refresh Token no encontrado"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void refreshToken_deberiaRetornar401CuandoElTokenEstaExpirado() throws Exception {

        when(authService.refreshToken(any(RefreshTokenRequest.class))).thenThrow(new RefreshTokenExpiradoException());

        mockMvc.perform(post("/auth/refresh-token")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(refreshTokenRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Refresh Token expirado"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void refreshToken_deberiaRetornar401CuandoElTokenNoEsValido() throws Exception {

        when(authService.refreshToken(any(RefreshTokenRequest.class))).thenThrow(new RefreshTokenNoValidoException());

        mockMvc.perform(
            post("/auth/refresh-token")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(refreshTokenRequest))
        )
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.message").value("Refresh Token inválido"));
    } 

    @Test
    @WithMockUser(roles = "USER")
    void logout_deberiaRetornar401CuandoElTokenNoEsValido() throws Exception {

        when(authService.logout(any(LogoutRequest.class))).thenThrow(new RefreshTokenNoValidoException());

        mockMvc.perform(
            post("/auth/logout")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(logoutRequest))
        )
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void logout_deberiaRetornar401CuandoNoEstaAutenticado() throws Exception {

        mockMvc.perform(
            post("/auth/logout")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(logoutRequest))
        )
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.message").value("No autenticado"));

        verify(authService, never()).logout(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void logout_deberiaRetornar403CuandoElRolNoEstaAutorizado() throws Exception {

        mockMvc.perform(
            post("/auth/logout")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(logoutRequest))
        )
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.message").value("Acceso denegado"));

        verify(authService, never()).logout(any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void logout_deberiaRetornar400CuandoElTokenEstaVacio() throws Exception {

        logoutRequest.setRefreshToken("");

        mockMvc.perform(
            post("/auth/logout")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(logoutRequest))
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.errors").isArray());

        verify(authService, never()).logout(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void me_deberiaRetornar403CuandoElRolNoEstaAutorizado() throws Exception {

        mockMvc.perform(
            get("/auth/me")
        )
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.message").value("Acceso denegado"));

        verify(authService, never()).me();
    }

    @Test
    @WithMockUser(roles = "USER")
    void me_deberiaRetornar404CuandoElUsuarioNoExiste() throws Exception {

        when(authService.me()).thenThrow(new UsuarioNoEncontradoException());

        mockMvc.perform(
            get("/auth/me")
        )
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.message").value("Usuario no encontrado"));
    }

    @Test
    void me_deberiaRetornar401CuandoNoEstaAutenticado() throws Exception {

        mockMvc.perform(
            get("/auth/me")
        )
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.message").value("No autenticado"));

        verify(authService, never()).me();
    }

}