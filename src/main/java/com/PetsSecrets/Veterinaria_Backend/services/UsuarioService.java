package com.PetsSecrets.Veterinaria_Backend.services;

import com.PetsSecrets.Veterinaria_Backend.dtos.LoginRequest;
import com.PetsSecrets.Veterinaria_Backend.dtos.RegisterRequest;
import com.PetsSecrets.Veterinaria_Backend.dtos.UpdateUserRequest;
import com.PetsSecrets.Veterinaria_Backend.models.Usuario;
import com.PetsSecrets.Veterinaria_Backend.repositories.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class UsuarioService {
    
    @Autowired
    private UsuarioRepository usuarioRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    public Usuario registrarUsuario(RegisterRequest registerRequest) {
        // Verificar si el email ya existe
        if (usuarioRepository.existsByEmail(registerRequest.getEmail())) {
            throw new RuntimeException("Error: El email ya está en uso!");
        }
        
        // Determinar el rol (por defecto 'usuario' si no se especifica)
        Usuario.Rol rolAsignado = registerRequest.getRol() != null 
                ? registerRequest.getRol() 
                : Usuario.Rol.usuario;
        
        // Crear nuevo usuario
        Usuario usuario = Usuario.builder()
                .nombreCompleto(registerRequest.getNombreCompleto())
                .email(registerRequest.getEmail())
                .telefono(registerRequest.getTelefono())
                .passwordHash(passwordEncoder.encode(registerRequest.getPassword()))
                .rol(rolAsignado)
                .fechaRegistro(LocalDateTime.now())
                .build();
        
        return usuarioRepository.save(usuario);
    }
    
    public Optional<Usuario> autenticarUsuario(LoginRequest loginRequest) {
        Optional<Usuario> usuario = usuarioRepository.findByEmail(loginRequest.getEmail());
        
        if (usuario.isPresent() && 
            usuario.get().getPasswordHash() != null &&
            passwordEncoder.matches(loginRequest.getPassword(), usuario.get().getPasswordHash())) {
            return usuario;
        }
        
        return Optional.empty();
    }

    public Usuario autenticarORegistrarConGoogle(String email, String nombreCompleto, String googleId, String fotoUrl) {
        Optional<Usuario> usuarioExistente = usuarioRepository.findByEmail(email);

        if (usuarioExistente.isPresent()) {
            Usuario usuario = usuarioExistente.get();
            boolean actualizado = false;

            if (usuario.getGoogleId() == null && googleId != null) {
                usuario.setGoogleId(googleId);
                actualizado = true;
            }
            if (fotoUrl != null && !fotoUrl.isBlank()) {
                String fotoActual = usuario.getFotoUrl();
                if (fotoActual == null || fotoActual.isBlank() || fotoActual.contains("googleusercontent.com")) {
                    if (!fotoUrl.equals(fotoActual)) {
                        usuario.setFotoUrl(fotoUrl);
                        actualizado = true;
                    }
                }
            }

            return actualizado ? usuarioRepository.save(usuario) : usuario;
        }

        String nombreFinal = (nombreCompleto != null && !nombreCompleto.isBlank())
                ? nombreCompleto
                : email.split("@")[0];

        Usuario nuevoUsuario = Usuario.builder()
                .nombreCompleto(nombreFinal)
                .email(email)
                .telefono(null)
                .passwordHash(null)
                .rol(Usuario.Rol.usuario)
                .authProvider(Usuario.AuthProvider.google)
                .googleId(googleId)
                .fotoUrl(fotoUrl)
                .fechaRegistro(LocalDateTime.now())
                .build();

        return usuarioRepository.save(nuevoUsuario);
    }
    
    public Optional<Usuario> buscarPorEmail(String email) {
        return usuarioRepository.findByEmail(email);
    }
    
    public void crearUsuarioAdminSiNoExiste() {
        String adminEmail = "admin@admin.com";
        
        if (!usuarioRepository.existsByEmail(adminEmail)) {
            Usuario admin = Usuario.builder()
                    .nombreCompleto("Administrador")
                    .email(adminEmail)
                    .telefono("999999999")
                    .passwordHash(passwordEncoder.encode("admin123"))
                    .rol(Usuario.Rol.admin)
                    .fechaRegistro(LocalDateTime.now())
                    .build();
            
            usuarioRepository.save(admin);
            System.out.println("Usuario administrador creado por defecto");
        }
    }
    
    // ============= MÉTODOS CRUD =============
    
    public List<Usuario> obtenerTodosLosUsuarios() {
        return usuarioRepository.findAll();
    }
    
    public Optional<Usuario> obtenerUsuarioPorId(Integer id) {
        return usuarioRepository.findById(id);
    }
    
    public Usuario actualizarUsuario(Integer id, UpdateUserRequest request) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con ID: " + id));
        
        // Verificar si el email ya existe en otro usuario
        if (!usuario.getEmail().equals(request.getEmail()) && 
            usuarioRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("El email ya está en uso por otro usuario");
        }
        
        usuario.setNombreCompleto(request.getNombreCompleto());
        usuario.setEmail(request.getEmail());
        usuario.setTelefono(request.getTelefono());
        usuario.setRol(request.getRol());
        
        // Solo actualizar contraseña si se proporciona
        if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
            usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }

        // Actualizar foto de perfil si se proporciona
        if (request.getFotoUrl() != null) {
            usuario.setFotoUrl(request.getFotoUrl().trim().isEmpty() ? null : request.getFotoUrl().trim());
        }
        
        return usuarioRepository.save(usuario);
    }

    public Usuario actualizarFotoPerfil(Integer id, String fotoUrl) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con ID: " + id));
        usuario.setFotoUrl(fotoUrl != null && !fotoUrl.trim().isEmpty() ? fotoUrl.trim() : null);
        return usuarioRepository.save(usuario);
    }
    
    public void eliminarUsuario(Integer id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con ID: " + id));
        
        // Prevenir eliminación del admin principal
        if ("admin@admin.com".equals(usuario.getEmail())) {
            throw new RuntimeException("No se puede eliminar el usuario administrador principal");
        }
        
        usuarioRepository.delete(usuario);
    }
}