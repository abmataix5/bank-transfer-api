package com.bancodemo.transferencias.seguridad;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.bancodemo.transferencias.dominio.Rol;

/** Qué rol puede usar cada ruta. Que una cuenta sea del usuario lo comprueban los servicios. */
@Configuration(proxyBeanMethods = false)
class ConfiguracionDeSeguridad {

    @Bean
    SecurityFilterChain reglasDeAcceso(
            HttpSecurity http, @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errores) {
        // Los filtros actúan antes que los controladores. Así sus errores tienen el mismo formato que los demás.
        AuthenticationEntryPoint sinIdentificar =
                (peticion, respuesta, ex) -> errores.resolveException(peticion, respuesta, null, ex);
        AccessDeniedHandler sinPermiso =
                (peticion, respuesta, ex) -> errores.resolveException(peticion, respuesta, null, ex);

        return http
                // El token va en una cabecera que el navegador no envía solo, así que no hay riesgo de CSRF.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rutas -> rutas
                        .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                        // Fuera del perfil "desarrollo" estas rutas no existen y responden 404.
                        .requestMatchers(HttpMethod.GET, "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                        .permitAll()
                        .requestMatchers("/cuentas/**", "/transferencias/**").hasRole(Rol.CLIENTE.name())
                        .requestMatchers("/auditoria/**").hasRole(Rol.AUDITOR.name())
                        .anyRequest().authenticated())
                .oauth2ResourceServer(servidor -> servidor
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(rolDelToken()))
                        .authenticationEntryPoint(sinIdentificar)
                        .accessDeniedHandler(sinPermiso))
                .exceptionHandling(excepciones -> excepciones
                        .authenticationEntryPoint(sinIdentificar)
                        .accessDeniedHandler(sinPermiso))
                .build();
    }

    private static JwtAuthenticationConverter rolDelToken() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName(EmisorDeTokens.CAMPO_ROL);
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(roles);
        return conversor;
    }
}
