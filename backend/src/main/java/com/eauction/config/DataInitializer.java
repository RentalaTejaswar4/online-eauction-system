package com.eauction.config;

import java.util.Arrays;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.eauction.entity.Category;
import com.eauction.entity.Role;
import com.eauction.entity.RoleName;
import com.eauction.repository.CategoryRepository;
import com.eauction.repository.RoleRepository;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initializeReferenceData(RoleRepository roleRepository,
            CategoryRepository categoryRepository) {
        return args -> {
            Arrays.stream(RoleName.values()).forEach(roleName ->
                    roleRepository.findByName(roleName).orElseGet(() -> roleRepository.save(new Role(roleName))));

            for (String categoryName : new String[] {
                    "Electronics", "Vehicles", "Furniture", "Mobiles",
                    "Laptops", "Books", "Fashion", "Collectibles" }) {
                if (!categoryRepository.existsByNameIgnoreCase(categoryName)) {
                    categoryRepository.save(new Category(categoryName));
                }
            }
        };
    }
}
