package com.academia.gestao.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@Configuration
public class SecurityConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http, AuthenticationProvider authenticationProvider)
            throws Exception {
        http
                .securityMatcher("/api/**")
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/planos/**").hasAuthority("Admin")
                        .requestMatchers(HttpMethod.PUT, "/api/planos/**").hasAuthority("Admin")
                        .requestMatchers(HttpMethod.DELETE, "/api/planos/**").hasAuthority("Admin")
                        .anyRequest().authenticated())
                .csrf(csrf -> csrf.disable())
                .httpBasic(basic -> {
                })
                .authenticationProvider(authenticationProvider);

        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain filterChain(HttpSecurity http, AuthenticationProvider authenticationProvider)
            throws Exception {

        http.authorizeHttpRequests(requests -> requests
                .requestMatchers("/css/**", "/error").permitAll()
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                .requestMatchers("/register", "/saveUser").hasAuthority("Admin")
                .requestMatchers("/planos/novo", "/planos/salvar", "/planos/editar/**", "/planos/atualizar/**",
                        "/planos/excluir/**")
                .hasAuthority("Admin")
                .requestMatchers("/modalidades/novo", "/modalidades/salvar", "/modalidades/editar/**",
                        "/modalidades/atualizar/**", "/modalidades/excluir/**")
                .hasAuthority("Admin")
                .requestMatchers("/instrutores/novo", "/instrutores/salvar", "/instrutores/editar/**",
                        "/instrutores/atualizar/**", "/instrutores/excluir/**")
                .hasAuthority("Admin")
                .requestMatchers("/alunos", "/alunos/**").hasAnyAuthority("Admin", "Recepcao")
                .requestMatchers("/matriculas", "/matriculas/**").hasAnyAuthority("Admin", "Recepcao")
                .requestMatchers("/mensalidades", "/mensalidades/**").hasAnyAuthority("Admin", "Recepcao")
                .requestMatchers("/pagamentos", "/pagamentos/**").hasAnyAuthority("Admin", "Recepcao")
                .requestMatchers("/acessos", "/acessos/**").hasAnyAuthority("Admin", "Recepcao")
                .requestMatchers("/minha-conta").hasAuthority("Aluno")
                .anyRequest().authenticated())
                .formLogin(login -> login
                        .loginPage("/login")
                        .defaultSuccessUrl("/", true)
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout"))
                .exceptionHandling(handling -> handling
                        .accessDeniedPage("/accessDenied"))
                .authenticationProvider(authenticationProvider);

        return http.build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider(UserDetailsService uds, BCryptPasswordEncoder encoder) {
        DaoAuthenticationProvider authenticationProvider = new DaoAuthenticationProvider(uds);
        authenticationProvider.setPasswordEncoder(encoder);
        return authenticationProvider;
    }

}
