package io.benedetto.springboottoheroku.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import io.benedetto.springboottoheroku.model.User;

@Repository
public interface RepoUser extends JpaRepository<User, Integer> {
    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    long countBySeedFalse();

    List<User> findBySeedFalseAndCreatedAtBefore(Instant cutoff);
}
