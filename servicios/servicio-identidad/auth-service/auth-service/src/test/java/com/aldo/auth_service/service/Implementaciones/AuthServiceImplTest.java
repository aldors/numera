package com.aldo.auth_service.service.Implementaciones;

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
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.aldo.auth_service.dtos.auth.LoginRequest;
import com.aldo.auth_service.dtos.auth.LoginResponse;
import com.aldo.auth_service.dtos.auth.LogoutRequest;
import com.aldo.auth_service.dtos.auth.MeResponse;
import com.aldo.auth_service.dtos.auth.RefreshTokenRequest;
import com.aldo.auth_service.dtos.auth.RegistroRequest;
import com.aldo.auth_service.dtos.auth.RegistroResponse;
import com.aldo.auth_service.entity.RefreshToken;
import com.aldo.auth_service.entity.Usuario;
import com.aldo.auth_service.enums.EstadoUsuario;
import com.aldo.auth_service.enums.Role;
import com.aldo.auth_service.exception.EmailExistenteException;
import com.aldo.auth_service.exception.RefreshTokenExpiradoException;
import com.aldo.auth_service.exception.RefreshTokenNoEncontradoException;
import com.aldo.auth_service.exception.RefreshTokenNoValidoException;
import com.aldo.auth_service.exception.UsuarioNoEncontradoException;
import com.aldo.auth_service.repository.RefreshTokenRepository;
import com.aldo.auth_service.repository.UsuarioRepository;
import com.aldo.auth_service.security.CurrentUserService;
import com.aldo.auth_service.security.HashTokenService;
import com.aldo.auth_service.security.JwtService;
import com.aldo.auth_service.security.UsuarioPrincipal;

@ExtendWith(MockitoExtension.class)
public class AuthServiceImplTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private UserDetailsService userDetailsService;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private HashTokenService hashTokenService;

    @InjectMocks
    private AuthServiceImpl authService;

    private RegistroRequest registroRequest;
    private LoginRequest loginRequest;
    private RefreshTokenRequest refreshTokenRequest;
    private LogoutRequest logoutRequest;

    private Usuario usuario;
    private UsuarioPrincipal usuarioPrincipal;
    private RefreshToken refreshTokenEntity;

    private final String rawRefreshToken = "refresh-token-original";
    private final String hashedRefreshToken = "hash-refresh-token";
    private final String accessToken = "access-token-generado";
    private final String refreshTokenJwt = "refresh-token-generado";
    private final String nuevoAccessToken = "nuevo-access-token";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "jwtExpirationRefreshToken", 604800000L);

        registroRequest = new RegistroRequest();
        registroRequest.setNombre("Aldo");
        registroRequest.setApellido("Ruiz");
        registroRequest.setEmail("aldo@test.com");
        registroRequest.setPassword("Password123");

        loginRequest = new LoginRequest();
        loginRequest.setEmail("aldo@test.com");
        loginRequest.setPassword("Password123");

        refreshTokenRequest = new RefreshTokenRequest();
        refreshTokenRequest.setRefreshToken(rawRefreshToken);

        logoutRequest = new LogoutRequest();
        logoutRequest.setRefreshToken(rawRefreshToken);

        usuario = Usuario.builder()
                .id(UUID.fromString("11111111-1111-1111-1111-111111111111"))
                .nombre("Aldo")
                .apellido("Ruiz")
                .email("aldo@test.com")
                .password("encoded-password")
                .rol(Role.USER)
                .estado(EstadoUsuario.ACTIVO)
                .build();

        usuarioPrincipal = new UsuarioPrincipal(
                usuario.getId(),
                usuario.getEmail(),
                usuario.getPassword(),
                true,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );

        refreshTokenEntity = RefreshToken.builder()
                .id(UUID.fromString("22222222-2222-2222-2222-222222222222"))
                .tokenHash(hashedRefreshToken)
                .usuario(usuario)
                .fechaExpiracion(Instant.now().plusSeconds(3600))
                .fechaRevocacion(null)
                .build();
    }

    //happy path

    @Test
    void registro_deberiaRegistrarUsuarioCuandoEmailNoExiste() {

        when(usuarioRepository.findByEmailIgnoreCase(registroRequest.getEmail())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(registroRequest.getPassword())).thenReturn("encoded-password");
        when(usuarioRepository.saveAndFlush(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario u = invocation.getArgument(0);
            u.setId(usuario.getId());
            return u;
        });

        RegistroResponse response = authService.registro(registroRequest);

        assertNotNull(response);
        assertEquals("Aldo", response.getNombre());
        assertEquals("Ruiz", response.getApellido());
        assertEquals("aldo@test.com", response.getEmail());
        assertEquals("USER", response.getRol());

        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).saveAndFlush(usuarioCaptor.capture());
        Usuario usuarioGuardado = usuarioCaptor.getValue();
        assertEquals("encoded-password", usuarioGuardado.getPassword());
        assertEquals(Role.USER, usuarioGuardado.getRol());
        verify(passwordEncoder).encode("Password123");
    }

    @Test
    void login_deberiaAutenticarYRetornarTokensCuandoCredencialesSonValidas() {

        when(userDetailsService.loadUserByUsername(loginRequest.getEmail())).thenReturn(usuarioPrincipal);
        when(usuarioRepository.findByEmailIgnoreCase(loginRequest.getEmail())).thenReturn(Optional.of(usuario));
        when(jwtService.generateAccessToken(usuarioPrincipal)).thenReturn(accessToken);
        when(jwtService.generateRefreshToken(usuarioPrincipal)).thenReturn(refreshTokenJwt);
        when(hashTokenService.calcularHash(refreshTokenJwt)).thenReturn(hashedRefreshToken);
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LoginResponse response = authService.login(loginRequest);

        assertNotNull(response);
        assertEquals(accessToken, response.getAccessToken());
        assertEquals(refreshTokenJwt, response.getRefreshToken());

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        ArgumentCaptor<RefreshToken> tokenCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(tokenCaptor.capture());
        RefreshToken tokenGuardado = tokenCaptor.getValue();
        assertEquals(hashedRefreshToken, tokenGuardado.getTokenHash());
        assertEquals(usuario, tokenGuardado.getUsuario());
        assertNotNull(tokenGuardado.getFechaExpiracion());
        assertTrue(tokenGuardado.getFechaExpiracion().isAfter(Instant.now()));
    }

    @Test
    void refreshToken_deberiaGenerarNuevoAccessTokenCuandoRefreshTokenEsValido() {

        when(hashTokenService.calcularHash(rawRefreshToken)).thenReturn(hashedRefreshToken);
        when(refreshTokenRepository.findByTokenHash(hashedRefreshToken)).thenReturn(Optional.of(refreshTokenEntity));
        when(userDetailsService.loadUserByUsername(usuario.getEmail())).thenReturn(usuarioPrincipal);
        when(jwtService.isValid(rawRefreshToken, usuarioPrincipal, "refresh")).thenReturn(true);
        when(jwtService.generateAccessToken(usuarioPrincipal)).thenReturn(nuevoAccessToken);

        LoginResponse response = authService.refreshToken(refreshTokenRequest);

        assertNotNull(response);
        assertEquals(nuevoAccessToken, response.getAccessToken());
        assertEquals(rawRefreshToken, response.getRefreshToken());
        verify(jwtService).generateAccessToken(usuarioPrincipal);
        verify(refreshTokenRepository, never()).findAllByUsuarioAndFechaRevocacionIsNull(any());
    }

    @Test
    void logout_deberiaRevocarRefreshTokenCuandoEsValidoYDelUsuarioActual() {

        when(hashTokenService.calcularHash(rawRefreshToken)).thenReturn(hashedRefreshToken);
        when(refreshTokenRepository.findByTokenHash(hashedRefreshToken)).thenReturn(Optional.of(refreshTokenEntity));
        when(currentUserService.obtenerUsuarioActual()).thenReturn(usuario);

        String response = authService.logout(logoutRequest);

        assertEquals("Sesión cerrada correctamente", response);
        assertNotNull(refreshTokenEntity.getFechaRevocacion());
    }

    @Test
    void me_deberiaRetornarDatosDelUsuarioActual() {
        
        when(currentUserService.obtenerUsuarioActual()).thenReturn(usuario);

        MeResponse response = authService.me();

        assertNotNull(response);
        assertEquals(usuario.getId(), response.getId());
        assertEquals(usuario.getNombre(), response.getNombre());
        assertEquals(usuario.getEmail(), response.getEmail());
        assertEquals("ACTIVO", response.getEstado());
        assertEquals("USER", response.getRol());
    }

    //error path

    @Test
    void registro_deberiaLanzarEmailExistenteExceptionCuandoEmailYaExiste() {

        when(usuarioRepository.findByEmailIgnoreCase(registroRequest.getEmail())).thenReturn(Optional.of(usuario));

        assertThrows(EmailExistenteException.class, () -> authService.registro(registroRequest));

        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void registro_deberiaLanzarEmailExistenteExceptionCuandoHayConflictoDeIntegridad() {

        when(usuarioRepository.findByEmailIgnoreCase(registroRequest.getEmail())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(registroRequest.getPassword())).thenReturn("encoded-password");
        when(usuarioRepository.saveAndFlush(any(Usuario.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThrows(EmailExistenteException.class, () -> authService.registro(registroRequest));
    }

    @Test
    void login_deberiaLanzarUsuarioNoEncontradoExceptionCuandoUsuarioNoExiste() {

        when(userDetailsService.loadUserByUsername(loginRequest.getEmail())).thenReturn(usuarioPrincipal);
        when(usuarioRepository.findByEmailIgnoreCase(loginRequest.getEmail())).thenReturn(Optional.empty());

        assertThrows(UsuarioNoEncontradoException.class, () -> authService.login(loginRequest));

        verify(jwtService, never()).generateAccessToken(any());
        verify(jwtService, never()).generateRefreshToken(any());
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void refreshToken_deberiaLanzarRefreshTokenNoEncontradoExceptionCuandoNoExiste() {

        when(hashTokenService.calcularHash(rawRefreshToken)).thenReturn(hashedRefreshToken);
        when(refreshTokenRepository.findByTokenHash(hashedRefreshToken)).thenReturn(Optional.empty());

        assertThrows(RefreshTokenNoEncontradoException.class, () -> authService.refreshToken(refreshTokenRequest));

        verify(userDetailsService, never()).loadUserByUsername(any());
    }

    @Test
    void refreshToken_deberiaLanzarRefreshTokenNoValidoExceptionCuandoEstaRevocado() {

        refreshTokenEntity.revocar();
        when(hashTokenService.calcularHash(rawRefreshToken)).thenReturn(hashedRefreshToken);
        when(refreshTokenRepository.findByTokenHash(hashedRefreshToken)).thenReturn(Optional.of(refreshTokenEntity));

        assertThrows(RefreshTokenNoValidoException.class, () -> authService.refreshToken(refreshTokenRequest));

        verify(userDetailsService, never()).loadUserByUsername(any());
        verify(jwtService, never()).generateAccessToken(any());
    }

    @Test
    void refreshToken_deberiaLanzarRefreshTokenExpiradoExceptionYRevocarCuandoEstaExpirado() {

        refreshTokenEntity.setFechaExpiracion(Instant.now().minusSeconds(60));
        when(hashTokenService.calcularHash(rawRefreshToken)).thenReturn(hashedRefreshToken);
        when(refreshTokenRepository.findByTokenHash(hashedRefreshToken)).thenReturn(Optional.of(refreshTokenEntity));

        assertThrows(RefreshTokenExpiradoException.class, () -> authService.refreshToken(refreshTokenRequest));

        assertNotNull(refreshTokenEntity.getFechaRevocacion());
        verify(userDetailsService, never()).loadUserByUsername(any());
        verify(jwtService, never()).generateAccessToken(any());
    }

    @Test
    void refreshToken_deberiaLanzarDisabledExceptionYRevocarTokensActivosCuandoUsuarioEstaDeshabilitado() {

        RefreshToken otroTokenActivo = RefreshToken.builder()
                .id(UUID.randomUUID())
                .tokenHash("otro-hash")
                .usuario(usuario)
                .fechaExpiracion(Instant.now().plusSeconds(3600))
                .build();

        UsuarioPrincipal usuarioDeshabilitado = new UsuarioPrincipal(
                usuario.getId(),
                usuario.getEmail(),
                usuario.getPassword(),
                false,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );

        when(hashTokenService.calcularHash(rawRefreshToken)).thenReturn(hashedRefreshToken);
        when(refreshTokenRepository.findByTokenHash(hashedRefreshToken)).thenReturn(Optional.of(refreshTokenEntity));
        when(userDetailsService.loadUserByUsername(usuario.getEmail())).thenReturn(usuarioDeshabilitado);
        when(refreshTokenRepository.findAllByUsuarioAndFechaRevocacionIsNull(usuario)).thenReturn(List.of(refreshTokenEntity, otroTokenActivo));

        assertThrows(DisabledException.class, () -> authService.refreshToken(refreshTokenRequest));

        assertNotNull(refreshTokenEntity.getFechaRevocacion());
        assertNotNull(otroTokenActivo.getFechaRevocacion());
        verify(refreshTokenRepository).findAllByUsuarioAndFechaRevocacionIsNull(usuario);
        verify(jwtService, never()).isValid(any(String.class), any(UsuarioPrincipal.class), any(String.class));
        verify(jwtService, never()).generateAccessToken(any());
    }

    @Test
    void refreshToken_deberiaLanzarRefreshTokenNoValidoExceptionCuandoJwtNoEsValido() {

        when(hashTokenService.calcularHash(rawRefreshToken)).thenReturn(hashedRefreshToken);
        when(refreshTokenRepository.findByTokenHash(hashedRefreshToken)).thenReturn(Optional.of(refreshTokenEntity));
        when(userDetailsService.loadUserByUsername(usuario.getEmail())).thenReturn(usuarioPrincipal);
        when(jwtService.isValid(rawRefreshToken, usuarioPrincipal, "refresh")).thenReturn(false);

        assertThrows(RefreshTokenNoValidoException.class, () -> authService.refreshToken(refreshTokenRequest));

        verify(jwtService, never()).generateAccessToken(any());
        assertNull(refreshTokenEntity.getFechaRevocacion());
    }

    @Test
    void logout_deberiaLanzarRefreshTokenNoEncontradoExceptionCuandoNoExiste() {

        when(hashTokenService.calcularHash(rawRefreshToken)).thenReturn(hashedRefreshToken);
        when(refreshTokenRepository.findByTokenHash(hashedRefreshToken)).thenReturn(Optional.empty());

        assertThrows(RefreshTokenNoEncontradoException.class, () -> authService.logout(logoutRequest));

        verify(currentUserService, never()).obtenerUsuarioActual();
    }

    @Test
    void logout_deberiaLanzarRefreshTokenNoValidoExceptionCuandoTokenNoPerteneceAlUsuarioActual() {

        Usuario otroUsuario = Usuario.builder()
                .id(UUID.fromString("99999999-9999-9999-9999-999999999999"))
                .nombre("Otro")
                .apellido("Usuario")
                .email("otro@test.com")
                .password("encoded-password")
                .rol(Role.USER)
                .estado(EstadoUsuario.ACTIVO)
                .build();

        when(hashTokenService.calcularHash(rawRefreshToken)).thenReturn(hashedRefreshToken);
        when(refreshTokenRepository.findByTokenHash(hashedRefreshToken)).thenReturn(Optional.of(refreshTokenEntity));
        when(currentUserService.obtenerUsuarioActual()).thenReturn(otroUsuario);

        assertThrows(RefreshTokenNoValidoException.class, () -> authService.logout(logoutRequest));

        assertNull(refreshTokenEntity.getFechaRevocacion());
    }

    @Test
    void logout_deberiaLanzarRefreshTokenNoValidoExceptionCuandoTokenYaEstaRevocado() {
        
        refreshTokenEntity.revocar();
        when(hashTokenService.calcularHash(rawRefreshToken)).thenReturn(hashedRefreshToken);
        when(refreshTokenRepository.findByTokenHash(hashedRefreshToken)).thenReturn(Optional.of(refreshTokenEntity));
        when(currentUserService.obtenerUsuarioActual()).thenReturn(usuario);

        assertThrows(RefreshTokenNoValidoException.class, () -> authService.logout(logoutRequest));
    }
}
