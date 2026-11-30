package dev.marcos.authserver;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

@Configuration
class UsersConfig {

    // Solo desarrollo: usuarios reales en BD cuando exista el registro.
    @Bean
    UserDetailsService users() {
        return new InMemoryUserDetailsManager(
                User.withUsername("dani").password("{noop}dani").roles("USER").build(),
                User.withUsername("ana").password("{noop}ana").roles("USER").build());
    }

}
