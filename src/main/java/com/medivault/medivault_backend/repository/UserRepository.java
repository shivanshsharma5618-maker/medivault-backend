package com.medivault.medivault_backend.repository;

import com.medivault.medivault_backend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Find user by username (used for login)
    Optional<User> findByUsername(String username);

    // Find user by email (optional, also useful for login)
    Optional<User> findByEmail(String email);

    // ✅ Duplicate checks
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
