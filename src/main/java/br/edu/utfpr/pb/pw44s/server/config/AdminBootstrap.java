package br.edu.utfpr.pb.pw44s.server.config;

import br.edu.utfpr.pb.pw44s.server.model.Role;
import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminBootstrap {

    @Bean
    ApplicationRunner initializeAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.username:}") String username,
            @Value("${app.admin.password:}") String password,
            @Value("${app.admin.display-name:Administrador}") String displayName,
            @Value("${app.admin.email:}") String email
    ) {
        return args -> {
            if (username.isBlank() || password.isBlank()) {
                return;
            }

            User admin = userRepository.findUserByUsername(username);
            if (admin == null) {
                admin = new User();
                admin.setUsername(username);
            }

            admin.setDisplayName(displayName);
            admin.setEmail(email.isBlank() ? null : email);
            admin.setPassword(passwordEncoder.encode(password));
            admin.setRole(Role.ADMIN);
            admin.setEnabled(true);
            userRepository.save(admin);
        };
    }
}
