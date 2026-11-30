package com.revisia.user_service;

import com.revisia.user_service.model.Role;
import com.revisia.user_service.model.User;
import com.revisia.user_service.repository.UserRepository;
import net.datafaker.Faker;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository repo;
    private final PasswordEncoder encoder;

    public DataSeeder(UserRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) return; // déjà rempli : on ne recrée pas

        Faker faker = new Faker(Locale.FRENCH);
        String pwd = encoder.encode("password");

        // 1 enseignant (compte de démo)
        repo.save(build("Prof. " + faker.name().lastName(), "prof@revisia.com", pwd, Role.TEACHER));

        // 30 étudiants avec des noms aléatoires
        for (int i = 1; i <= 30; i++) {
            String name = faker.name().firstName() + " " + faker.name().lastName();
            repo.save(build(name, "etudiant" + i + "@revisia.com", pwd, Role.STUDENT));
        }
        System.out.println(">>> 1 enseignant + 30 etudiants crees (mot de passe : password)");
    }

    private User build(String name, String email, String pwd, Role role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPassword(pwd);
        u.setRole(role);
        u.setAvatarUrl("https://i.pravatar.cc/150?u=" + email);
        return u;
    }
}