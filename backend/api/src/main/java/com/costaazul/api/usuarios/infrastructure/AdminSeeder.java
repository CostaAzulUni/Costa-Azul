package com.costaazul.api.usuarios.infrastructure;

import com.costaazul.api.usuarios.domain.Account;
import com.costaazul.api.usuarios.domain.AppRole;
import com.costaazul.api.usuarios.domain.UserRole;
import com.costaazul.api.usuarios.repository.AccountRepository;
import com.costaazul.api.usuarios.repository.AppRoleRepository;
import com.costaazul.api.usuarios.repository.UserRoleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.seed.admin.enabled", havingValue = "true")
public class AdminSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final AccountRepository accountRepository;
    private final AppRoleRepository appRoleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminSeeder(AccountRepository accountRepository, AppRoleRepository appRoleRepository,
                       UserRoleRepository userRoleRepository, PasswordEncoder passwordEncoder,
                       @Value("${app.seed.admin.email}") String adminEmail,
                       @Value("${app.seed.admin.password}") String adminPassword) {
        this.accountRepository = accountRepository;
        this.appRoleRepository = appRoleRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (adminPassword == null || adminPassword.length() < 12) {
            throw new IllegalStateException(
                    "ADMIN_SEED_ENABLED=true, mas ADMIN_PASSWORD não foi definida (mínimo 12 caracteres) no .env.");
        }

        AppRole superAdminRole = appRoleRepository.findByRoleName("SUPER_ADMIN")
                .orElseGet(() -> {
                    AppRole newRole = new AppRole();
                    newRole.setRoleName("SUPER_ADMIN");
                    newRole.setDescription("Administrador Geral do Sistema");
                    return appRoleRepository.save(newRole);
                });

        if (accountRepository.findByEmail(adminEmail).isEmpty()) {
            Account admin = new Account();
            admin.setName("Administrador Costa Azul");
            admin.setEmail(adminEmail);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            Account savedAdmin = accountRepository.save(admin);

            UserRole userRole = new UserRole();
            userRole.setAccount(savedAdmin);
            userRole.setAppRole(superAdminRole);
            userRoleRepository.save(userRole);

            log.info("Admin de desenvolvimento criado: {}", adminEmail);   // nunca logar a senha
        }
    }
}