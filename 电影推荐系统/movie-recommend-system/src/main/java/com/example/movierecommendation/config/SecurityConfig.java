package com.example.movierecommendation.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig extends WebSecurityConfigurerAdapter {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;
    
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    
    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http
            .csrf().disable()
            .cors()
            .and()
            .headers().frameOptions().sameOrigin()
            .and()
            .authorizeRequests()
                .antMatchers(
                        "/api/user/register",
                        "/api/user/login",
                        "/api/movies",
                        "/api/movies/**",
                        "/api/square/overview",
                        "/api/recommendations/hot",
                        "/api/lists/share/**",
                        "/api/lists/featured",
                        "/api/data/**",
                        "/ws/**",
                        "/topic/**",
                        // 管理员接口（合并自管理后台）
                        "/admin/**"
                ).permitAll()
                .antMatchers(
                        "/api/user/info",
                        "/api/user/preference",
                        "/api/user/tags",
                        "/api/user/stats",
                        "/api/user/delete",
                        "/api/recommendations/personal",
                        "/api/recommendations/personal-with-reason",
                        "/api/feedback",
                        "/api/lists",
                        "/api/lists/**",
                        "/api/square/like/**",
                        "/api/square/bookmark/**",
                        "/api/stats/**",
                        "/api/movies/*/rate",
                        "/api/movies/*/my-rating",
                        "/api/follow/**",
                        "/api/watchlist/**",
                        "/api/achievements",
                        "/api/activity/**",
                        "/api/messages/**",
                        "/api/compare/**",
                        "/api/ai/**"
                ).authenticated()
                .anyRequest().permitAll()
            .and()
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
    }
}