package com.aldo.auth_service.service.Implementaciones;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aldo.auth_service.dtos.auth.LoginRequest;
import com.aldo.auth_service.dtos.auth.LoginResponse;
import com.aldo.auth_service.dtos.auth.LogoutRequest;
import com.aldo.auth_service.dtos.auth.MeResponse;
import com.aldo.auth_service.dtos.auth.RefreshTokenRequest;
import com.aldo.auth_service.dtos.auth.RegistroRequest;
import com.aldo.auth_service.dtos.auth.RegistroResponse;
import com.aldo.auth_service.entity.RefreshToken;
import com.aldo.auth_service.entity.Usuario;
import com.aldo.auth_service.exception.EmailExistenteException;
import com.aldo.auth_service.exception.RefreshTokenExpiradoException;
import com.aldo.auth_service.exception.RefreshTokenNoEncontradoException;
import com.aldo.auth_service.exception.RefreshTokenNoValidoException;
import com.aldo.auth_service.exception.UsuarioNoEncontradoException;
import com.aldo.auth_service.mapper.LoginMapper;
import com.aldo.auth_service.mapper.RegistroMapper;
import com.aldo.auth_service.repository.RefreshTokenRepository;
import com.aldo.auth_service.repository.UsuarioRepository;
import com.aldo.auth_service.security.CurrentUserService;
import com.aldo.auth_service.security.HashTokenService;
import com.aldo.auth_service.security.JwtService;
import com.aldo.auth_service.security.UsuarioPrincipal;
import com.aldo.auth_service.service.Interfaces.AuthService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final CurrentUserService currentUserService;
    private final HashTokenService hashTokenService;

    @Value("${jwt.expiration-refresh-token}")
    private long jwtExpirationRefreshToken;

    @Override
    @Transactional
    public RegistroResponse registro(RegistroRequest registroRequest) {

        if(usuarioRepository.findByEmailIgnoreCase(registroRequest.getEmail()).isPresent()){
            throw new EmailExistenteException();
        }

        Usuario usuario = RegistroMapper.toEntity(registroRequest);
        usuario.setPassword(passwordEncoder.encode(usuario.getPassword()));

        try {
            return RegistroMapper.toResponse(usuarioRepository.saveAndFlush(usuario));
        } catch (DataIntegrityViolationException ex) {
            throw new EmailExistenteException();
        }
    }

    @Override
    @Transactional
    public LoginResponse login(LoginRequest loginRequest) {
        
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(
                loginRequest.getEmail(),
                loginRequest.getPassword()
            )
        );

        UsuarioPrincipal usuarioPrincipal = (UsuarioPrincipal) userDetailsService.loadUserByUsername(
                                                loginRequest.getEmail()
                                            );

        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(loginRequest.getEmail())
        .orElseThrow(() -> new UsuarioNoEncontradoException());
                
        String accessToken = jwtService.generateAccessToken(usuarioPrincipal);
        String refreshToken = jwtService.generateRefreshToken(usuarioPrincipal);

        String tokenHash = hashTokenService.calcularHash(refreshToken);
        
        RefreshToken refreshTokenEntity = RefreshToken.builder()
            .tokenHash(tokenHash)
            .usuario(usuario)
            .fechaExpiracion(Instant.now().plusSeconds(jwtExpirationRefreshToken / 1000))
            .build();

        refreshTokenRepository.save(refreshTokenEntity);

        return LoginMapper.toResponse(accessToken, refreshToken);
    }
    
    @Override
    @Transactional(noRollbackFor = {DisabledException.class, RefreshTokenExpiradoException.class})
    public LoginResponse refreshToken(RefreshTokenRequest refreshTokenRequest) {

        String tokenRecibido = refreshTokenRequest.getRefreshToken();
        String tokenHash = hashTokenService.calcularHash(tokenRecibido);

        RefreshToken refreshTokenEntity = refreshTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new RefreshTokenNoEncontradoException());

        if (refreshTokenEntity.getFechaRevocacion() != null) {
            throw new RefreshTokenNoValidoException();
        }

        if (!refreshTokenEntity.getFechaExpiracion().isAfter(Instant.now())) {
            refreshTokenEntity.revocar();
            throw new RefreshTokenExpiradoException();
        }

        Usuario usuario = refreshTokenEntity.getUsuario();

        UsuarioPrincipal usuarioPrincipal = (UsuarioPrincipal) userDetailsService.loadUserByUsername(
                                                usuario.getEmail()
                                            );

        if (!usuarioPrincipal.isEnabled()) {
            refreshTokenRepository.findAllByUsuarioAndFechaRevocacionIsNull(usuario).forEach(RefreshToken::revocar);
            throw new DisabledException("La cuenta está desactivada");
        }

        if (!jwtService.isValid(tokenRecibido, usuarioPrincipal, "refresh")) {
            throw new RefreshTokenNoValidoException();
        }

        String nuevoAccessToken = jwtService.generateAccessToken(usuarioPrincipal);

        return LoginMapper.toResponse(nuevoAccessToken, tokenRecibido);
    }

    @Override
    @Transactional
    public String logout(LogoutRequest logoutRequest) {

        String tokenRecibido = logoutRequest.getRefreshToken();
        String tokenHash = hashTokenService.calcularHash(tokenRecibido);

        RefreshToken refreshTokenEntity = refreshTokenRepository
            .findByTokenHash(tokenHash)
            .orElseThrow(RefreshTokenNoEncontradoException::new);

        Usuario usuarioActual = currentUserService.obtenerUsuarioActual();

        if (!refreshTokenEntity.getUsuario().getId().equals(usuarioActual.getId())) {
            throw new RefreshTokenNoValidoException();
        }

        if (refreshTokenEntity.getFechaRevocacion() != null) {
            throw new RefreshTokenNoValidoException();
        }

        refreshTokenEntity.revocar();

        return "Sesión cerrada correctamente";
    }

    @Override
    public MeResponse me() {

        Usuario usuario = currentUserService.obtenerUsuarioActual();
        return new MeResponse(
            usuario.getId(),
            usuario.getNombre(), 
            usuario.getEmail(), 
            usuario.getEstado().name(), 
            usuario.getRol().name()
        );
    }
}
