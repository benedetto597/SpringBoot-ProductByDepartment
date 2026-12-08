package io.benedetto.springboottoheroku.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DemoProperties {

    @Value("${app.demo-mode:false}")
    private boolean demoMode;

    @Value("${app.demo-ttl-hours:24}")
    private int demoTtlHours;

    @Value("${app.max-demo-rows:50}")
    private int maxDemoRows;

    @Value("${app.max-demo-users:200}")
    private int maxDemoUsers;

    @Value("${app.cookie-secure:true}")
    private boolean cookieSecure;

    public boolean isDemoMode() {
        return demoMode;
    }

    public int getDemoTtlHours() {
        return Math.max(1, demoTtlHours);
    }

    public int getMaxDemoRows() {
        return Math.max(1, maxDemoRows);
    }

    public int getMaxDemoUsers() {
        return Math.max(1, maxDemoUsers);
    }

    public boolean isCookieSecure() {
        return cookieSecure;
    }
}
