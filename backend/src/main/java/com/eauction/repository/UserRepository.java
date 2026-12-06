package com.eauction.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.eauction.entity.User;
import com.eauction.entity.RoleName;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByUsername(String username);

    boolean existsByEmailIgnoreCase(String email);

    @Query("select count(distinct u) from User u join u.roles r where r.name = :roleName")
    long countByRoleName(@Param("roleName") RoleName roleName);

    @Query("select count(distinct u) from User u join u.roles r "
            + "where r.name = :roleName and u.active = true and u.emailVerified = true")
    long countActiveVerifiedByRoleName(@Param("roleName") RoleName roleName);
}
