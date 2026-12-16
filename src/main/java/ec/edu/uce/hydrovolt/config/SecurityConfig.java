
package ec.edu.uce.hydrovolt.config;

import ec.edu.uce.hydrovolt.model.Usuario;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.time.LocalDateTime;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final IotApiKeyFilter iotApiKeyFilter;

    public SecurityConfig(IotApiKeyFilter iotApiKeyFilter) {
        this.iotApiKeyFilter = iotApiKeyFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(
            UsuarioRepository usuarioRepository) {

        return username -> {
            Usuario usuario = usuarioRepository.findByUsername(username)
                    .orElseThrow(() -> new UsernameNotFoundException(
                            "Usuario no encontrado: " + username));

            boolean cuentaNoBloqueada =
                    usuario.getBloqueadoHasta() == null
                    || !usuario.getBloqueadoHasta()
                            .isAfter(LocalDateTime.now());

            return User.withUsername(usuario.getUsername())
                    .password(usuario.getPasswordHash())
                    .roles(usuario.getRol().name())
                    .disabled(!usuario.isActivo())
                    .accountLocked(!cuentaNoBloqueada)
                    .build();
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CustomAuthSuccessHandler successHandler,
            CustomAuthFailureHandler failureHandler) throws Exception {

        http
                .addFilterBefore(
                        iotApiKeyFilter,
                        UsernamePasswordAuthenticationFilter.class)

                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/api/v1/telemetria/**"))

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/login",
                                "/403",
                                "/error")
                        .permitAll()

                        .requestMatchers("/api/v1/telemetria/**")
                        .hasRole("IOT_SIMULATOR")

                        .requestMatchers(
                                "/admin/**",
                                "/usuarios/**",
                                "/auditoria/**",
                                "/catalogo/**",
                                "/embalses/**")
                        .hasRole("ADMIN")

                        .requestMatchers(
                                "/planta/**",
                                "/simulacion/**",
                                "/pedidos/**",
                                "/historial/**",
                                "/telemetria/**")
                        .hasAnyRole("JEFE_PLANTA", "ADMIN")

                        .anyRequest().authenticated()
                )

                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler(successHandler)
                        .failureHandler(failureHandler)
                        .permitAll()
                )

                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )

                .exceptionHandling(ex -> ex
                        .accessDeniedPage("/403"));

        return http.build();
    }
}
