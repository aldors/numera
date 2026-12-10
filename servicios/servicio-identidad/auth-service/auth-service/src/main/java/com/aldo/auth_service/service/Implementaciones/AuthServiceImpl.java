package com.aldo.auth_service.service.Implementaciones;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aldo.auth_service.dtos.auth.RegistroRequest;
import com.aldo.auth_service.dtos.auth.RegistroResponse;
import com.aldo.auth_service.entity.Usuario;
import com.aldo.auth_service.exception.EmailExistenteException;
import com.aldo.auth_service.mapper.RegistroMapper;
import com.aldo.auth_service.repository.UsuarioRepository;
import com.aldo.auth_service.service.Interfaces.AuthService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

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
    
}
