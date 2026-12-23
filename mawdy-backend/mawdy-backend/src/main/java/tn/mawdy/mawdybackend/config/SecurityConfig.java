
package tn.mawdy.mawdybackend.config;

import tn.mawdy.mawdybackend.security.CustomUserDetailsService;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

    // =====================================================
    // PASSWORD ENCODER
    // =====================================================

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // =====================================================
    // AUTHENTICATION PROVIDER
    // =====================================================

    @Bean
    public DaoAuthenticationProvider authenticationProvider(
            CustomUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return provider;
    }

    // =====================================================
    // AUTHENTICATION MANAGER
    // =====================================================

    @Bean
    public AuthenticationManager authenticationManager(
            DaoAuthenticationProvider authenticationProvider) {

        return new ProviderManager(authenticationProvider);
    }

    // =====================================================
    // CORS CONFIGURATION
    // =====================================================

    @Value("${app.cors.allowed-origin-patterns:http://localhost:*,http://127.0.0.1:*}")
    private String allowedOriginPatterns;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        List<String> origins = Arrays.stream(allowedOriginPatterns.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        configuration.setAllowedOriginPatterns(origins);
        configuration.setAllowedMethods(List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
        ));

        configuration.setAllowedHeaders(List.of("*"));

        configuration.setAllowCredentials(true);

        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    // =====================================================
    // SECURITY FILTER CHAIN
    // =====================================================

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
                .cors(Customizer.withDefaults())

                .csrf(csrf -> csrf.disable())

                .authorizeHttpRequests(auth -> auth

                        // =====================================
                        // DEPARTEMENTS
                        // =====================================

                        // Lecture des départements
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/departements/**"
                        ).hasAnyRole(
                                "ADMIN",
                                "RESPONSABLE_SERVICE",
                                "EMPLOYE",
                                "FINANCE"
                        )

                        // Création des départements
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/departements/**"
                        ).hasRole("ADMIN")

                        // Modification des départements
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/departements/**"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/departements/**"
                        ).hasRole("ADMIN")

                        // Suppression des départements
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/departements/**"
                        ).hasRole("ADMIN")


                        // =====================================
                        // UTILISATEURS
                        // =====================================

                        // Profil personnel :
                        // Tous les utilisateurs authentifiés
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/utilisateurs/me"
                        ).authenticated()

                        // Gestion des comptes :
                        // ADMIN uniquement
                        .requestMatchers(
                                "/api/utilisateurs/**"
                        ).hasRole("ADMIN")


                        // =====================================
                        // AUTRES ENDPOINTS
                        // =====================================

                        // Tous les autres endpoints
                        // nécessitent une authentification
                        .anyRequest().authenticated()
                )

                .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}
