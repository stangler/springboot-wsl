package com.example.springbootwsl;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.springbootwsl.entity.User;
import com.example.springbootwsl.repository.UserRepository;

@Component
public class DemoRunner implements CommandLineRunner {

    private final UserRepository userRepository;

    public DemoRunner(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        User user = new User();
        user.setName("Test User");
        user.setEmail("test@example.com");
        user.setPassword("password");
        userRepository.save(user);
        System.out.println("[create] id=" + user.getId() + " name=" + user.getName());

        User found = userRepository.findById(user.getId()).orElse(null);
        System.out.println("[find] id=" + found.getId() + " email=" + found.getEmail());

        long count = userRepository.count();
        System.out.println("[all] count=" + count);

        userRepository.deleteById(user.getId());
        System.out.println("[delete] done");

        long afterCount = userRepository.count();
        System.out.println("[count] " + afterCount);
    }
}
