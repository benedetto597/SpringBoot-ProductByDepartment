package io.benedetto.springboottoheroku.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import io.benedetto.springboottoheroku.config.DemoProperties;
import io.benedetto.springboottoheroku.model.ERole;
import io.benedetto.springboottoheroku.model.User;
import io.benedetto.springboottoheroku.repository.RepoCategory;
import io.benedetto.springboottoheroku.repository.RepoProduct;
import io.benedetto.springboottoheroku.repository.RepoUser;

@Service
public class DemoMaintenanceService {

    private final DemoProperties demoProperties;
    private final RepoProduct repoProduct;
    private final RepoCategory repoCategory;
    private final RepoUser repoUser;

    public DemoMaintenanceService(DemoProperties demoProperties, RepoProduct repoProduct,
            RepoCategory repoCategory, RepoUser repoUser) {
        this.demoProperties = demoProperties;
        this.repoProduct = repoProduct;
        this.repoCategory = repoCategory;
        this.repoUser = repoUser;
    }

    @Transactional
    public void purgeExpiredIfDemoMode() {
        if (!demoProperties.isDemoMode()) {
            return;
        }
        Instant cutoff = Instant.now().minus(demoProperties.getDemoTtlHours(), ChronoUnit.HOURS);
        repoProduct.deleteExpiredVisitorProducts(cutoff);
        repoCategory.deleteExpiredUnusedVisitorCategories(cutoff);
        // Admins are promoted by hand in the database, so they are not throwaway visitor accounts.
        List<User> expiredUsers = repoUser.findBySeedFalseAndCreatedAtBefore(cutoff).stream()
            .filter(user -> user.getRoles().stream().noneMatch(role -> role.getName() == ERole.ROLE_ADMIN))
            .toList();
        if (!expiredUsers.isEmpty()) {
            repoUser.deleteAll(expiredUsers);
            repoUser.flush();
        }
    }
}
