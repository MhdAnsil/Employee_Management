package com.telious.worksphere.repository;

import com.telious.worksphere.domain.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    /** Used during authentication to load the account by its login name. */
    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);
}
