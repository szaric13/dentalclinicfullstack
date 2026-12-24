package com.dentalclinic.identity;

import com.dentalclinic.shared.security.ProblemResponseWriter;
import com.dentalclinic.shared.security.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration(proxyBeanMethods = false)
@RequiredArgsConstructor
class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final ProblemResponseWriter problemWriter;

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        String patient = Role.PATIENT.name();
        String doctor = Role.DOCTOR.name();
        String admin = Role.ADMIN.name();
        return http
                // Access is granted by the Authorization header, which other sites cannot send. The only cookie renews
                // or ends a session; it is SameSite=Strict and its answers cannot be read from elsewhere.
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e.authenticationEntryPoint(problemWriter).accessDeniedHandler(problemWriter))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**", "/api/public/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/reviews/doctors/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/reviews/doctors/**").hasRole(patient)
                        .requestMatchers("/api/patient/**").hasRole(patient)
                        .requestMatchers("/api/doctor/**").hasAnyRole(doctor, admin)
                        .requestMatchers("/api/admin/**").hasRole(admin)
                        .requestMatchers("/actuator/health/**").permitAll()
                        // A new endpoint is closed until someone decides who may call it.
                        .requestMatchers("/api/**", "/actuator/**").denyAll()
                        // What remains is the static frontend and the API documentation.
                        .anyRequest().permitAll())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
