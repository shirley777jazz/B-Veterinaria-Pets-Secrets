package com.PetsSecrets.Veterinaria_Backend.services;

import com.PetsSecrets.Veterinaria_Backend.models.Usuario;
import com.PetsSecrets.Veterinaria_Backend.repositories.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {
    
    @Autowired
    private UsuarioRepository usuarioRepository;

    @Override
    @Transactional
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado con email: " + email));

        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        Usuario.Rol rol = usuario.getRol() != null ? usuario.getRol() : Usuario.Rol.usuario;
        String rolName = rol.name().toUpperCase();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + rolName));
        if ("USUARIO".equals(rolName)) {
            authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
        } else if ("ADMIN".equals(rolName)) {
            authorities.add(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"));
        }

        // Google OAuth users have passwordHash == null, but Spring Security's User requires a non-null password.
        String password = usuario.getPasswordHash() != null ? usuario.getPasswordHash() : "";

        return User.builder()
                .username(usuario.getEmail())
                .password(password)
                .authorities(authorities)
                .build();
    }
}