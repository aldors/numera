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
        
        refreshTokenRepository.deleteByUsuario(usuario);
        
        String accessToken = jwtService.generateAccessToken(usuarioPrincipal);
        String refreshToken = jwtService.generateRefreshToken(usuarioPrincipal);
        
        RefreshToken refreshTokenEntity = RefreshToken.builder()
            .token(refreshToken)
            .usuario(usuario)
            .fechaExpiracion(Instant.now().plusSeconds(jwtExpirationRefreshToken / 1000))
            .build();

        refreshTokenRepository.save(refreshTokenEntity);

        return LoginMapper.toResponse(accessToken, refreshToken);
    }
    
    @Override
    @Transactional(noRollbackFor = {DisabledException.class, RefreshTokenExpiradoException.class})
    public LoginResponse refreshToken(RefreshTokenRequest refreshTokenRequest) {
        
        RefreshToken refreshTokenEntity = refreshTokenRepository.findByToken(refreshTokenRequest.getRefreshToken())
            .orElseThrow(() -> new RefreshTokenNoEncontradoException());

        Instant fechaExpiracion = refreshTokenEntity.getFechaExpiracion();

        if(fechaExpiracion == null || fechaExpiracion.isBefore(Instant.now())){
            refreshTokenRepository.deleteByToken(refreshTokenRequest.getRefreshToken());
            throw new RefreshTokenExpiradoException();
        }

        Usuario usuario = refreshTokenEntity.getUsuario();
        String email = usuario.getEmail();

        UsuarioPrincipal usuarioPrincipal = (UsuarioPrincipal) userDetailsService.loadUserByUsername(
                                                email
                                            );

        if(!usuarioPrincipal.isEnabled()){
            refreshTokenRepository.deleteByUsuario(usuario);
            throw new DisabledException("La cuenta está desactivada");
        }

        if(!jwtService.isValid(refreshTokenRequest.getRefreshToken(), usuarioPrincipal, "refresh")){
            throw new RefreshTokenNoValidoException();
        }

        String nuevoAccesToken = jwtService.generateAccessToken(usuarioPrincipal);

        return LoginMapper.toResponse(nuevoAccesToken, refreshTokenRequest.getRefreshToken());
    }

    @Override
    @Transactional
    public String logout(LogoutRequest logoutRequest) {

        if(!refreshTokenRepository.findByToken(logoutRequest.getRefreshToken()).isPresent()){
            throw new RefreshTokenNoEncontradoException();
        }

        refreshTokenRepository.deleteByToken(logoutRequest.getRefreshToken());

        return "Sesión cerrada correctamente";
    }

    @Override
    public MeResponse me() {

        Usuario usuario = currentUserService.obtenerUsuarioActual();
        return new MeResponse(usuario.getNombre(), usuario.getEmail(), usuario.getEstado().name(), usuario.getRol().name());
    }
}
