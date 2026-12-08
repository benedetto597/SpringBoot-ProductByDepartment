package io.benedetto.springboottoheroku.repository;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import io.benedetto.springboottoheroku.model.Category;

public interface RepoCategory extends JpaRepository<Category, Integer> {
    long countBySeedFalse();

    Optional<Category> findByNameAndSeedTrue(String name);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM Category c WHERE c.seed = false AND c.createdAt < :cutoff AND NOT EXISTS (SELECT 1 FROM Product p WHERE p.category = c)")
    int deleteExpiredUnusedVisitorCategories(@Param("cutoff") Instant cutoff);
}
