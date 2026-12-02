package com.museo.egipcio.config;

import org.springframework.boot.web.servlet.ServletListenerRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;

import com.museo.egipcio.security.AccesoDenegadoHandler;
import com.museo.egipcio.security.CustomUserDetailsService;
import com.museo.egipcio.security.EntradaLoginEntryPoint;
import com.museo.egipcio.security.LoginFailureHandler;
import com.museo.egipcio.security.LoginSuccessHandler;
import com.museo.egipcio.security.LogoutExitosoHandler;

import jakarta.servlet.DispatcherType;

/**
 * Seguridad basada en sesiones HTTP. CSRF permanece habilitado (valor por defecto)
 * y toda ruta no clasificada se deniega.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String[] RUTAS_PUBLICAS = {
            "/", "/galeria", "/galeria/", "/historia", "/historia/",
            "/login", "/registro", "/creditos",
            // Consulta pública y borradores de invitados; comprar y reservar exige /cliente/** (ROLE_CLIENTE).
            "/tickets", "/tickets/", "/tickets/borrador", "/reservas", "/reservas/", "/reservas/borrador",
            "/css/**", "/js/**", "/img/**", "/models/**", "/vendor/**", "/webjars/**", "/favicon.svg", "/robots.txt",
            "/error"
    };

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Lista de sesiones abiertas: permite cerrar todas las de un usuario (cambio de contraseña, bloqueo). */
    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /** Avisa al registro cuando una sesión termina. */
    @Bean
    public static ServletListenerRegistrationBean<HttpSessionEventPublisher> httpSessionEventPublisher() {
        return new ServletListenerRegistrationBean<>(new HttpSessionEventPublisher());
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(
            CustomUserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider proveedor = new DaoAuthenticationProvider(userDetailsService);
        proveedor.setPasswordEncoder(passwordEncoder);
        return proveedor;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            DaoAuthenticationProvider authenticationProvider,
            LoginSuccessHandler loginSuccessHandler,
            LoginFailureHandler loginFailureHandler,
            LogoutExitosoHandler logoutExitosoHandler,
            AccesoDenegadoHandler accesoDenegadoHandler,
            EntradaLoginEntryPoint entradaLogin,
            SessionRegistry sessionRegistry) throws Exception {

        http
                .authenticationProvider(authenticationProvider)
                .authorizeHttpRequests(auth -> auth
                        // Reenvíos internos (página 403) y páginas de error de Spring.
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                        .requestMatchers(RUTAS_PUBLICAS).permitAll()
                        // Disponibilidad y precios: solo lectura pública. Comprar exige /cliente/**.
                        .requestMatchers(HttpMethod.GET, "/api/tickets/**", "/api/reservas/**").permitAll()
                        .requestMatchers("/cliente/**").hasRole("CLIENTE")
                        .requestMatchers("/empleado/**").hasRole("EMPLEADO")
                        .requestMatchers("/admin/**").hasRole("ADMINISTRADOR")
                        .anyRequest().denyAll())
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("correo")
                        .passwordParameter("password")
                        .successHandler(loginSuccessHandler)
                        .failureHandler(loginFailureHandler)
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout") // Solo POST con token CSRF.
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler(logoutExitosoHandler))
                .sessionManagement(sesion -> sesion
                        // Nuevo identificador de sesión tras autenticarse (evita la fijación de sesión).
                        .sessionFixation(fijacion -> fijacion.changeSessionId())
                        // Sin límite de sesiones, pero registradas: una sesión cerrada desde el servidor
                        // se rechaza en su siguiente petición.
                        .maximumSessions(-1)
                        .sessionRegistry(sessionRegistry)
                        .expiredUrl("/login?expirada"))
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint(entradaLogin)
                        .accessDeniedHandler(accesoDenegadoHandler));

        return http.build();
    }
}
