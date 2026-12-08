package io.benedetto.springboottoheroku.repository;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import io.benedetto.springboottoheroku.model.Product;

public interface RepoProduct extends JpaRepository<Product, Integer> {
    long countBySeedFalse();

    boolean existsByCategoryId(int categoryId);

    Optional<Product> findByNameAndSeedTrue(String name);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM Product p WHERE p.seed = false AND p.createdAt < :cutoff")
    int deleteExpiredVisitorProducts(@Param("cutoff") Instant cutoff);
}
