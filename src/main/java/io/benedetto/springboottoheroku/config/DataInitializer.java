package io.benedetto.springboottoheroku.config;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import io.benedetto.springboottoheroku.model.Category;
import io.benedetto.springboottoheroku.model.ERole;
import io.benedetto.springboottoheroku.model.Product;
import io.benedetto.springboottoheroku.model.Role;
import io.benedetto.springboottoheroku.repository.RepoCategory;
import io.benedetto.springboottoheroku.repository.RepoProduct;
import io.benedetto.springboottoheroku.repository.RepoRole;

@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    private final RepoRole repoRole;
    private final RepoCategory repoCategory;
    private final RepoProduct repoProduct;
    private final DemoProperties demoProperties;

    public DataInitializer(RepoRole repoRole, RepoCategory repoCategory, RepoProduct repoProduct,
            DemoProperties demoProperties) {
        this.repoRole = repoRole;
        this.repoCategory = repoCategory;
        this.repoProduct = repoProduct;
        this.demoProperties = demoProperties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (ERole roleName : ERole.values()) {
            if (repoRole.findByName(roleName).isEmpty()) {
                repoRole.save(new Role(roleName));
            }
        }

        if (!demoProperties.isDemoMode()) {
            return;
        }

        Map<String, Category> categories = new LinkedHashMap<>();
        categories.put("Electronics", ensureSeedCategory("Electronics",
            "Portable gadgets, wireless audio gear, and everyday tech accessories"));
        categories.put("Home & Kitchen", ensureSeedCategory("Home & Kitchen",
            "Compact appliances, stoneware, and ambient lighting for modern homes"));
        categories.put("Outdoor Gear", ensureSeedCategory("Outdoor Gear",
            "Lightweight packs, hydration gear, and camp essentials for trails"));
        categories.put("Office Supplies", ensureSeedCategory("Office Supplies",
            "Ergonomic desk tools, notebooks, and workspace organizers"));

        ensureSeedProduct("ArcWave Wireless Headphones",
            "Over-ear Bluetooth headphones with 30-hour battery and soft cushions",
            new BigDecimal("79.99"), 25, "/img/electronics.svg", categories.get("Electronics"));
        ensureSeedProduct("LumaDock USB-C Hub",
            "7-in-1 aluminum hub with HDMI output, SD reader, and power delivery",
            new BigDecimal("34.50"), 60, "/img/electronics.svg", categories.get("Electronics"));
        ensureSeedProduct("PulseMini Portable Speaker",
            "Splash-resistant compact speaker with balanced acoustic output",
            new BigDecimal("45.00"), 40, "/img/electronics.svg", categories.get("Electronics"));

        ensureSeedProduct("BreezePour Electric Kettle",
            "Gooseneck stainless kettle with adjustable temperature presets",
            new BigDecimal("52.00"), 30, "/img/kitchen.svg", categories.get("Home & Kitchen"));
        ensureSeedProduct("NordicClay Coffee Mug Set",
            "Set of four matte ceramic mugs suited for daily hot beverages",
            new BigDecimal("24.99"), 55, "/img/home.svg", categories.get("Home & Kitchen"));
        ensureSeedProduct("TerraGlow Desk Lamp",
            "Warm-tone LED table lamp with touch dimmer and linen shade",
            new BigDecimal("38.75"), 22, "/img/home.svg", categories.get("Home & Kitchen"));

        ensureSeedProduct("TrailPeak Daypack 24L",
            "Water-repellent hiking backpack with padded straps and bottle pockets",
            new BigDecimal("64.00"), 18, "/img/outdoor.svg", categories.get("Outdoor Gear"));
        ensureSeedProduct("AeroFlask Insulated Bottle",
            "Double-wall 750 ml vacuum flask keeping drinks cold all day",
            new BigDecimal("28.00"), 70, "/img/outdoor.svg", categories.get("Outdoor Gear"));
        ensureSeedProduct("SummitBeam Camp Lantern",
            "Rechargeable collapsible lantern with three brightness levels",
            new BigDecimal("31.50"), 35, "/img/outdoor.svg", categories.get("Outdoor Gear"));

        ensureSeedProduct("FlexRise Laptop Stand",
            "Foldable anodized stand elevating screens for comfortable posture",
            new BigDecimal("42.00"), 45, "/img/office.svg", categories.get("Office Supplies"));
        ensureSeedProduct("GridNote Dotted Notebook",
            "Hardcover A5 dot-grid journal with 192 thick fountain-friendly pages",
            new BigDecimal("14.50"), 120, "/img/office.svg", categories.get("Office Supplies"));
        ensureSeedProduct("CalmClick Ergonomic Mouse",
            "Quiet-click wireless mouse sculpted for long desk sessions",
            new BigDecimal("29.99"), 50, "/img/office.svg", categories.get("Office Supplies"));

        logger.info("Demo seed categories and products verified.");
    }

    private Category ensureSeedCategory(String name, String description) {
        return repoCategory.findByNameAndSeedTrue(name)
            .orElseGet(() -> repoCategory.save(new Category(name, description, true)));
    }

    private void ensureSeedProduct(String name, String description, BigDecimal price, int quantity,
            String image, Category category) {
        if (repoProduct.findByNameAndSeedTrue(name).isEmpty()) {
            repoProduct.save(new Product(name, description, price, quantity, image, category, true));
        }
    }
}
