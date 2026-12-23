package mk.ukim.finki.wp.lab.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class WebSecurityConfig {

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
                User.withUsername("admin").password(encoder.encode("admin")).roles("ADMIN").build(),
                User.withUsername("bojan.zavojchevski").password(encoder.encode("manager1")).roles("MANAGER").build(),
                User.withUsername("marija.cvetanova").password(encoder.encode("manager2")).roles("MANAGER").build(),
                User.withUsername("stanko.dzeparoski").password(encoder.encode("manager3")).roles("MANAGER").build(),
                User.withUsername("user1").password(encoder.encode("user1")).roles("USER").build(),
                User.withUsername("user2").password(encoder.encode("user2")).roles("USER").build()
        );
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/h2", "/h2/**", "/servlet/**",
                                "/teams/delete/**", "/leagues/delete/**").hasRole("ADMIN")
                        .requestMatchers("/favorites", "/favorites/**").hasRole("USER")
                        .requestMatchers("/my-league", "/my-league/**").hasRole("MANAGER")
                        .requestMatchers("/teams/team-form", "/teams/team-form/**",
                                "/teams/add", "/teams/edit/**", "/players").hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers(HttpMethod.POST, "/teamDetails").hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers(HttpMethod.GET, "/", "/teams", "/teamDetails").permitAll()
                        .requestMatchers("/login", "/error", "/access-denied", "/css/**").permitAll()
                        .anyRequest().authenticated())
                .formLogin(login -> login.loginPage("/login")
                        .failureUrl("/login?error")
                        .successHandler((request, response, authentication) -> {
                            boolean isManager = authentication.getAuthorities().stream()
                                    .anyMatch(a -> a.getAuthority().equals("ROLE_MANAGER"));
                            response.sendRedirect(request.getContextPath()
                                    + (isManager ? "/my-league" : "/teams"));
                        }).permitAll())
                .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login?logout"))
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2/**", "/servlet/**"))
                .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin))
                .exceptionHandling(ex -> ex.accessDeniedPage("/access-denied"));
        return http.build();
    }
}
