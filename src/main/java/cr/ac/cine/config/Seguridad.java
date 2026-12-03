package cr.ac.cine.config;

import cr.ac.cine.repository.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class Seguridad {
    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService usuarios(UsuarioRepository repositorio) {
        return correo -> repositorio.findByEmailIgnoreCase(correo.strip()).map(u ->
                User.withUsername(u.getEmail()).password(u.getPassword())
                        .roles(u.getRol().getNombre()).disabled(!u.isActivo()).build())
                .orElseThrow(() -> new UsernameNotFoundException("Cuenta no encontrada"));
    }

    @Bean
    SecurityFilterChain configurarSeguridad(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(rutas -> rutas
                        .requestMatchers("/", "/cartelera", "/contacto", "/registro", "/login", "/error", "/css/**").permitAll()
                        .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                        .requestMatchers("/reservas", "/reservas/**").hasRole("USUARIO")
                        .anyRequest().denyAll())
                .formLogin(login -> login.loginPage("/login").successHandler((req, res, auth) -> {
                    boolean admin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
                    res.sendRedirect(req.getContextPath() + (admin ? "/admin" : "/cartelera"));
                }))
                .logout(logout -> logout.logoutSuccessUrl("/login?salida"))
                .build();
    }
}
