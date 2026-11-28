package es.iesjuanbosco.incidenciasspring;

import com.jayway.jsonpath.JsonPath;
import es.iesjuanbosco.incidenciasspring.config.SecurityConfig;
import es.iesjuanbosco.incidenciasspring.controller.AuthController;
import es.iesjuanbosco.incidenciasspring.controller.IncidenciaController;
import es.iesjuanbosco.incidenciasspring.controller.UsuarioController;
import es.iesjuanbosco.incidenciasspring.entity.Incidencia;
import es.iesjuanbosco.incidenciasspring.entity.Usuario;
import es.iesjuanbosco.incidenciasspring.repository.IncidenciaRepository;
import es.iesjuanbosco.incidenciasspring.repository.UsuarioRepository;
import es.iesjuanbosco.incidenciasspring.service.IncidenciaService;
import es.iesjuanbosco.incidenciasspring.service.JwtService;
import es.iesjuanbosco.incidenciasspring.service.UsuarioService;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AuthController.class, IncidenciaController.class, UsuarioController.class},
        properties = "app.jwt.secret=" + AuthControllerTests.CLAVE_PRUEBAS)
@Import({SecurityConfig.class, UsuarioService.class, JwtService.class, IncidenciaService.class})
class AuthControllerTests {
    static final String CLAVE_PRUEBAS = "aW5jaWRlbmNpYXMtdGVzdC1uby1zZWNyZXRvLTEyMzQ=";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @MockitoBean
    private IncidenciaRepository incidenciaRepository;

    @Test
    void registraUnaVezConFechaHashYRolBasico() throws Exception {
        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombreUsuario":"Ana","password":"clavePrueba","fechaNacimiento":"2000-05-12","rol":"ADMIN"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombreUsuario").value("Ana"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.fechaNacimiento").doesNotExist());

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).saveAndFlush(captor.capture());
        Usuario usuario = captor.getValue();
        assertThat(usuario.getFechaNacimiento()).isEqualTo(LocalDate.of(2000, 5, 12));
        assertThat(usuario.getRol()).isEqualTo(Usuario.RolUsuario.USER);
        assertThat(usuario.getPassword()).isNotEqualTo("clavePrueba");
        assertThat(passwordEncoder.matches("clavePrueba", usuario.getPassword())).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "\"2999-01-01\""})
    void rechazaFechaAusenteOFutura(String fechaNacimiento) throws Exception {
        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombreUsuario":"Ana","password":"clavePrueba","fechaNacimiento":%s}
                                """.formatted(fechaNacimiento)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void rechazaPasswordDeMasDe72Bytes() throws Exception {
        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombreUsuario":"Ana","password":"%s","fechaNacimiento":"2000-05-12"}
                                """.formatted("ñ".repeat(37))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void devuelveConflictoSiElNombreYaExiste() throws Exception {
        when(usuarioRepository.existsByNombreUsuarioIgnoreCase("Ana")).thenReturn(true);

        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombreUsuario":"Ana","password":"clavePrueba","fechaNacimiento":"2000-05-12"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void autenticaConLasCredencialesDelUsuarioGuardado() throws Exception {
        Usuario usuario = Usuario.builder()
                .id("usuario-ana")
                .nombreUsuario("Ana")
                .password(passwordEncoder.encode("clavePrueba"))
                .rol(Usuario.RolUsuario.USER)
                .activo(true)
                .build();
        when(usuarioRepository.findByNombreUsuarioIgnoreCase("ana")).thenReturn(Optional.of(usuario));

        String respuesta = mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombreUsuario":"ana","password":"clavePrueba"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(respuesta, "$.token");

        Jwt jwt = new SecurityConfig(new JwtService(CLAVE_PRUEBAS)).jwtDecoder().decode(token);
        assertThat(jwt.getSubject()).isEqualTo(usuario.getId());
        assertThat(jwt.getClaimAsString("iss")).isEqualTo(JwtService.EMISOR);
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("ROLE_USER");
        assertThat(jwt.getClaimAsString("appVersion")).isEqualTo("1");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofHours(24));
        assertThat(jwt.getClaims()).doesNotContainKeys("fechaNacimiento", "password");

        mvc.perform(get("/incidencias").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());

        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombreUsuario":"ana","password":"incorrecta"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rechazaPeticionesSinTokenConTokenInvalidoOCaducado() throws Exception {
        String caducado = Jwts.builder()
                .subject("usuario-ana")
                .issuer(JwtService.EMISOR)
                .expiration(Date.from(Instant.now().minus(Duration.ofMinutes(5))))
                .signWith(new JwtService(CLAVE_PRUEBAS).getSecretKey(), Jwts.SIG.HS256)
                .compact();

        mvc.perform(get("/incidencias")).andExpect(status().isUnauthorized());
        mvc.perform(get("/incidencias").header(HttpHeaders.AUTHORIZATION, "Bearer invalido"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/incidencias").header(HttpHeaders.AUTHORIZATION, "Bearer " + caducado))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(incidenciaRepository);
    }

    @Test
    void frontendAccesibleSinToken() throws Exception {
        for (String ruta : List.of("/", "/index.html", "/styles.css", "/app.js")) {
            mvc.perform(get(ruta)).andExpect(status().isOk());
        }
    }

    @Test
    void limitaLaLecturaBasicaAlAutor() throws Exception {
        when(incidenciaRepository.findByIdAndUsuario_Id(15L, "ana")).thenReturn(Optional.empty());
        when(incidenciaRepository.findById(15L)).thenReturn(
                Optional.of(Incidencia.builder().id(15L).titulo("Proyector").build()));

        mvc.perform(get("/incidencias").header(HttpHeaders.AUTHORIZATION, bearer("ana", "USER")))
                .andExpect(status().isOk());
        mvc.perform(get("/incidencias/15").header(HttpHeaders.AUTHORIZATION, bearer("ana", "USER")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/incidencias/15").header(HttpHeaders.AUTHORIZATION, bearer("luis", "TECNICO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Proyector"));
        verify(incidenciaRepository).findByUsuario_Id("ana");
    }

    @Test
    void creaLaIncidenciaConElAutorDelTokenYEstadoInicial() throws Exception {
        Usuario ana = Usuario.builder().id("ana").nombreUsuario("Ana").build();
        when(usuarioRepository.findById("ana")).thenReturn(Optional.of(ana));
        when(incidenciaRepository.save(any(Incidencia.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        mvc.perform(post("/incidencias").header(HttpHeaders.AUTHORIZATION, bearer("ana", "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Proyector","descripcion":"Sin señal","autorId":"luis","estadoAveria":"RESUELTA"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.autorId").value("ana"))
                .andExpect(jsonPath("$.estadoAveria").value("ABIERTA"));
    }

    @Test
    void limitaElCambioDeEstadoYElBorradoPorRol() throws Exception {
        Incidencia incidencia = Incidencia.builder().id(15L).titulo("Proyector")
                .estadoAveria(Incidencia.EstadoAveria.ABIERTA).build();
        when(incidenciaRepository.findById(15L)).thenReturn(Optional.of(incidencia));

        mvc.perform(patch("/incidencias/15/estado").header(HttpHeaders.AUTHORIZATION, bearer("ana", "USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("\"RESUELTA\""))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/incidencias/15/estado").header(HttpHeaders.AUTHORIZATION, bearer("luis", "TECNICO"))
                        .contentType(MediaType.APPLICATION_JSON).content("\"RESUELTA\""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoAveria").value("RESUELTA"));
        mvc.perform(delete("/incidencias/15").header(HttpHeaders.AUTHORIZATION, bearer("luis", "TECNICO")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/incidencias/15").header(HttpHeaders.AUTHORIZATION, bearer("admin", "ADMIN")))
                .andExpect(status().isNoContent());
        verify(incidenciaRepository).delete(incidencia);
    }

    @Test
    void soloAdminGestionaUsuariosYElRolDebeSerValido() throws Exception {
        Usuario ana = Usuario.builder().id("ana").nombreUsuario("Ana").rol(Usuario.RolUsuario.USER).build();
        when(usuarioRepository.findAll()).thenReturn(List.of(ana));
        when(usuarioRepository.findById("ana")).thenReturn(Optional.of(ana));

        mvc.perform(get("/usuarios").header(HttpHeaders.AUTHORIZATION, bearer("luis", "TECNICO")))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/usuarios/ana/rol?rol=TECNICO").header(HttpHeaders.AUTHORIZATION, bearer("luis", "TECNICO")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/usuarios").header(HttpHeaders.AUTHORIZATION, bearer("admin", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rol").value("USER"))
                .andExpect(jsonPath("$[0].password").doesNotExist());
        mvc.perform(patch("/usuarios/ana/rol?rol=2").header(HttpHeaders.AUTHORIZATION, bearer("admin", "ADMIN")))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/usuarios/ana/rol?rol=TECNICO").header(HttpHeaders.AUTHORIZATION, bearer("admin", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("TECNICO"));
    }

    private String bearer(String id, String rol) {
        String token = Jwts.builder().subject(id).issuer(JwtService.EMISOR)
                .expiration(Date.from(Instant.now().plus(Duration.ofMinutes(5))))
                .claim("roles", List.of("ROLE_" + rol))
                .signWith(new JwtService(CLAVE_PRUEBAS).getSecretKey(), Jwts.SIG.HS256)
                .compact();
        return "Bearer " + token;
    }
}
