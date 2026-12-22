package com.eauction.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.eauction.security.GitHubOAuth2UserService;
import com.eauction.security.JwtAuthenticationFilter;
import com.eauction.security.OAuthLoginFailureHandler;
import com.eauction.security.OAuthLoginSuccessHandler;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final GitHubOAuth2UserService gitHubOAuth2UserService;
    private final OAuthLoginSuccessHandler oauthLoginSuccessHandler;
    private final OAuthLoginFailureHandler oauthLoginFailureHandler;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
            GitHubOAuth2UserService gitHubOAuth2UserService,
            @Lazy OAuthLoginSuccessHandler oauthLoginSuccessHandler,
            @Lazy OAuthLoginFailureHandler oauthLoginFailureHandler) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.gitHubOAuth2UserService = gitHubOAuth2UserService;
        this.oauthLoginSuccessHandler = oauthLoginSuccessHandler;
        this.oauthLoginFailureHandler = oauthLoginFailureHandler;
    }

    @Bean
    public org.springframework.security.crypto.password.PasswordEncoder passwordEncoder() {
        return new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> {})
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                    .requestMatchers("/api/health", "/api/auth/**", "/oauth2/**",
                            "/login/oauth2/**", "/error").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/auctions", "/api/auctions/*", "/api/auctions/*/bids",
                            "/api/categories", "/api/auction-files/*").permitAll()
                    .anyRequest().authenticated())
                .oauth2Login(oauth -> oauth
                    .userInfoEndpoint(userInfo -> userInfo.userService(gitHubOAuth2UserService))
                    .successHandler(oauthLoginSuccessHandler)
                    .failureHandler(oauthLoginFailureHandler))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
