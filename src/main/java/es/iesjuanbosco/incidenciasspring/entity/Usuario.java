package es.iesjuanbosco.incidenciasspring.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDate;
import java.util.List;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties({"username", "authorities", "enabled", "accountNonExpired",
        "accountNonLocked", "credentialsNonExpired"})
public class Usuario implements UserDetails {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(unique = true)
    private String nombreUsuario;

    private RolUsuario rol;

    @JsonIgnore
    @Column(nullable = false)
    private String password;

    @JsonIgnore
    private LocalDate fechaNacimiento;

    private Boolean activo;

    @JsonIgnore
    @OneToMany(mappedBy = "usuario")
    private List<Incidencia> incidencias;

    @Override
    public String getUsername() {
        return nombreUsuario;
    }

    @Override
    public List<GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }

    @Override
    public boolean isEnabled() {
        return Boolean.TRUE.equals(activo);
    }

    public enum RolUsuario {
        USER,
        TECNICO,
        ADMIN
    }
}
