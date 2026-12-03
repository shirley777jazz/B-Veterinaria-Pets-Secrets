package com.PetsSecrets.Veterinaria_Backend;

import com.PetsSecrets.Veterinaria_Backend.controllers.CitaController;
import com.PetsSecrets.Veterinaria_Backend.controllers.MascotaController;
import com.PetsSecrets.Veterinaria_Backend.controllers.PedidoController;
import com.PetsSecrets.Veterinaria_Backend.jwt.JwtAuthenticationFilter;
import com.PetsSecrets.Veterinaria_Backend.jwt.JwtUtils;
import com.PetsSecrets.Veterinaria_Backend.models.Usuario;
import com.PetsSecrets.Veterinaria_Backend.repositories.UsuarioRepository;
import com.PetsSecrets.Veterinaria_Backend.services.CitaService;
import com.PetsSecrets.Veterinaria_Backend.services.MascotaService;
import com.PetsSecrets.Veterinaria_Backend.services.PedidoService;
import com.PetsSecrets.Veterinaria_Backend.services.UserDetailsServiceImpl;
import com.PetsSecrets.Veterinaria_Backend.services.UsuarioService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class GoogleAuthModuleAccessTests {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private MascotaService mascotaService;

    @Mock
    private CitaService citaService;

    @Mock
    private UsuarioService usuarioService;

    @Mock
    private PedidoService pedidoService;

    private UserDetailsServiceImpl userDetailsService;
    private JwtUtils jwtUtils;
    private JwtAuthenticationFilter jwtFilter;
    private Usuario googleUser;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();

        userDetailsService = new UserDetailsServiceImpl();
        ReflectionTestUtils.setField(userDetailsService, "usuarioRepository", usuarioRepository);

        jwtUtils = new JwtUtils();
        ReflectionTestUtils.setField(jwtUtils, "jwtSecret",
                "mySecretKey12345678901234567890123456789012345678901234567890");
        ReflectionTestUtils.setField(jwtUtils, "jwtExpirationMs", 3600000L);

        jwtFilter = new JwtAuthenticationFilter();
        ReflectionTestUtils.setField(jwtFilter, "jwtUtils", jwtUtils);
        ReflectionTestUtils.setField(jwtFilter, "userDetailsService", userDetailsService);

        googleUser = Usuario.builder()
                .id(42)
                .nombreCompleto("Usuario Google")
                .email("google.user@gmail.com")
                .telefono(null)
                .passwordHash(null)
                .rol(Usuario.Rol.usuario)
                .authProvider(Usuario.AuthProvider.google)
                .googleId("sub-123456")
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loadUserByUsername_succeedsForGoogleUserWithNullPasswordHash() {
        when(usuarioRepository.findByEmail("google.user@gmail.com"))
                .thenReturn(Optional.of(googleUser));

        UserDetails details = userDetailsService.loadUserByUsername("google.user@gmail.com");

        assertEquals("google.user@gmail.com", details.getUsername());
        assertNotNull(details.getPassword());
        assertTrue(details.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_USER")));
        assertTrue(details.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_USUARIO")));
    }

    @Test
    void jwtFilter_authenticatesGoogleUserAndAllowsUserModules() throws Exception {
        when(usuarioRepository.findByEmail("google.user@gmail.com"))
                .thenReturn(Optional.of(googleUser));
        when(mascotaService.obtenerMascotasPorUsuario(42)).thenReturn(Collections.emptyList());
        when(citaService.obtenerCitasPorUsuario(42)).thenReturn(Collections.emptyList());
        when(pedidoService.obtenerPedidosPorUsuario(42)).thenReturn(Collections.emptyList());

        String token = jwtUtils.generateJwtToken(googleUser.getEmail());

        MockHttpServletRequest filterRequest = new MockHttpServletRequest("GET", "/api/mascotas/mis-mascotas");
        filterRequest.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse filterResponse = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        jwtFilter.doFilter(filterRequest, filterResponse, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth, "La autenticación debe quedar establecida en el SecurityContext para usuarios de Google");
        assertEquals("google.user@gmail.com", auth.getName());

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(
                new MascotaController(mascotaService, usuarioRepository),
                new CitaController(citaService, usuarioService, usuarioRepository),
                new PedidoController(pedidoService, usuarioRepository)
        ).build();

        mockMvc.perform(get("/api/mascotas/mis-mascotas"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        mockMvc.perform(get("/api/citas/mis-citas"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        mockMvc.perform(get("/api/pedidos/mis-pedidos"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }
}
