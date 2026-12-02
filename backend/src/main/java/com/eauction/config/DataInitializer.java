package com.eauction.config;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.eauction.entity.Auction;
import com.eauction.entity.AuctionStatus;
import com.eauction.entity.Category;
import com.eauction.entity.Role;
import com.eauction.entity.RoleName;
import com.eauction.entity.User;
import com.eauction.repository.AuctionRepository;
import com.eauction.repository.CategoryRepository;
import com.eauction.repository.RoleRepository;
import com.eauction.repository.UserRepository;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initializeReferenceData(RoleRepository roleRepository,
            CategoryRepository categoryRepository, UserRepository userRepository,
            AuctionRepository auctionRepository) {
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

            seedRandomAuctions(categoryRepository, userRepository, roleRepository, auctionRepository);
        };
    }

    private void seedRandomAuctions(CategoryRepository categoryRepository, UserRepository userRepository,
            RoleRepository roleRepository, AuctionRepository auctionRepository) {
        if (auctionRepository.count() >= 8) {
            return;
        }

        List<Category> categories = categoryRepository.findAll();
        if (categories.isEmpty()) {
            return;
        }

        User seller = userRepository.findAll().stream()
                .filter(user -> user.getRoles().stream().anyMatch(role -> role.getName() == RoleName.SELLER))
                .findFirst()
                .orElseGet(() -> createDefaultSeller(userRepository, roleRepository));

        Random random = new Random();
        List<Auction> auctions = new ArrayList<>();
        Instant now = Instant.now();
        String[] titlePrefixes = {"Vintage", "Premium", "Collector", "Limited", "New Arrival", "Signature", "Pro", "Heritage"};
        String[] descriptorNames = {"Laptop", "Camera", "Chair", "Watch", "Cycle", "Desk", "Speaker", "Sneaker", "Table", "Phone"};

        for (int index = 0; index < 8; index++) {
            Category category = categories.get(random.nextInt(categories.size()));
            Auction auction = Auction.create();
            auction.setSeller(seller);
            auction.setCategory(category);
            auction.setTitle(titlePrefixes[index % titlePrefixes.length] + " " + descriptorNames[index % descriptorNames.length]);
            auction.setDescription("Auto-generated showcase lot for " + category.getName() + ". This item is designed to demonstrate the live auction catalogue.");
            auction.setImageUrl("https://images.unsplash.com/photo-1493246507139-91e8fad9978e?auto=format&fit=crop&w=1200&q=80");
            auction.setStartingPrice(new BigDecimal(1000 + (index * 350)));
            auction.setMinimumBidIncrement(new BigDecimal(50 + (index * 10)));
            auction.setStartTime(now.minusSeconds(900 + index * 60L));
            auction.setEndTime(now.plusSeconds((2 + index % 4L) * 86400L));
            auction.setStatus(AuctionStatus.ACTIVE);
            auction.setApproved(true);
            auctions.add(auction);
        }

        auctionRepository.saveAll(auctions);
    }

    private User createDefaultSeller(UserRepository userRepository, RoleRepository roleRepository) {
        Role sellerRole = roleRepository.findByName(RoleName.SELLER)
                .orElseThrow(() -> new IllegalStateException("Seller role not configured"));
        User seller = new User("demoSeller", "demo.seller@example.com",
                "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92eN2va9WlKdbb5eWA8j2",
                "Demo", "Seller");
        seller.setRoles(java.util.Set.of(sellerRole));
        return userRepository.save(seller);
    }
}
