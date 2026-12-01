package com.PetsSecrets.Veterinaria_Backend.models;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "usuarios")
@Data
@Builder
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "nombre_completo", nullable = false)
    private String nombreCompleto;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "telefono")
    private String telefono;

    @Column(name = "password_hash")
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "rol")
    @Builder.Default
    private Rol rol = Rol.usuario;

    @Enumerated(EnumType.STRING)
    @Column(name = "auth_provider", nullable = false)
    @Builder.Default
    private AuthProvider authProvider = AuthProvider.local;

    @Column(name = "google_id")
    private String googleId;

    @Column(name = "foto_url", length = 500)
    private String fotoUrl;

    @Column(name = "fecha_registro")
    @Builder.Default
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    // Relación con mascotas (un usuario puede tener muchas mascotas)
    @OneToMany(mappedBy = "usuario", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private List<Mascota> mascotas;

    // Relación con adopciones (un usuario puede tener muchas solicitudes de adopción)
    @OneToMany(mappedBy = "usuario", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private List<Adopcion> adopciones;

    public Usuario() {
    }

    public Usuario(Integer id, String nombreCompleto, String email, String telefono,
                   String passwordHash, Rol rol, AuthProvider authProvider,
                   String googleId, String fotoUrl, LocalDateTime fechaRegistro,
                   List<Mascota> mascotas, List<Adopcion> adopciones) {
        this.id = id;
        this.nombreCompleto = nombreCompleto;
        this.email = email;
        this.telefono = telefono;
        this.passwordHash = passwordHash;
        this.rol = rol != null ? rol : Rol.usuario;
        this.authProvider = authProvider != null ? authProvider : AuthProvider.local;
        this.googleId = googleId;
        this.fotoUrl = fotoUrl;
        this.fechaRegistro = fechaRegistro != null ? fechaRegistro : LocalDateTime.now();
        this.mascotas = mascotas;
        this.adopciones = adopciones;
    }

    public enum Rol {
        usuario,
        admin
    }

    public enum AuthProvider {
        local,
        google
    }

    // Método auxiliar para obtener nombre (para compatibilidad)
    public String getNombre() {
        return this.nombreCompleto;
    }
}
