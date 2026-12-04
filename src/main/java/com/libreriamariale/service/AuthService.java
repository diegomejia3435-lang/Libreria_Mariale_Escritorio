package com.libreriamariale.service;

import com.libreriamariale.dto.UsuarioResponse;
import com.libreriamariale.exception.BusinessValidationException;
import com.libreriamariale.model.Rol;
import com.libreriamariale.model.Usuario;
import com.libreriamariale.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UsuarioResponse autenticar(String username, String password, Rol rolEsperado) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new BusinessValidationException("Ingresa tu usuario y contraseña para continuar.");
        }

        Usuario usuario = usuarioRepository.findByUsernameIgnoreCase(username.trim())
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new BusinessValidationException(
                        "El usuario o la contraseña no corresponden al rol seleccionado."));

        if (!passwordEncoder.matches(password, usuario.getPassword()) || usuario.getRol() != rolEsperado) {
            throw new BusinessValidationException(
                    "El usuario o la contraseña no corresponden al rol seleccionado.");
        }

        return new UsuarioResponse(
                usuario.getId(),
                usuario.getUsername(),
                usuario.getNombreCompleto(),
                usuario.getRol()
        );
    }
}
