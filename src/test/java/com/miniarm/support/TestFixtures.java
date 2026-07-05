package com.miniarm.support;

import com.miniarm.model.DeploymentRequest;
import com.miniarm.model.Environment;
import com.miniarm.model.Organization;
import com.miniarm.model.User;
import com.miniarm.model.enums.DeploymentStatus;
import com.miniarm.model.enums.EnvironmentStatus;
import com.miniarm.model.enums.EnvironmentType;
import com.miniarm.model.enums.OrganizationPlan;
import com.miniarm.model.enums.OrganizationStatus;
import com.miniarm.model.enums.Role;

import java.time.Instant;
import java.util.UUID;

/** Hand-rolled object mothers so tests stay short and intent-revealing. */
public final class TestFixtures {

    private TestFixtures() {}

    public static Organization org() {
        Organization o = Organization.builder()
                .name("Acme")
                .slug("acme")
                .plan(OrganizationPlan.FREE)
                .status(OrganizationStatus.ACTIVE)
                .build();
        o.setId(UUID.randomUUID());
        o.setCreatedAt(Instant.now());
        o.setUpdatedAt(Instant.now());
        return o;
    }

    public static User user(Organization org, Role role) {
        User u = User.builder()
                .fullName("Test User")
                .email("user@acme.test")
                .passwordHash("$2a$10$hash")
                .role(role)
                .enabled(true)
                .organization(org)
                .build();
        u.setId(UUID.randomUUID());
        u.setCreatedAt(Instant.now());
        u.setUpdatedAt(Instant.now());
        return u;
    }

    public static Environment environment(Organization org) {
        Environment e = Environment.builder()
                .name("dev")
                .type(EnvironmentType.DEV)
                .status(EnvironmentStatus.HEALTHY)
                .endpointUrl("https://dev.acme.test")
                .organization(org)
                .build();
        e.setId(UUID.randomUUID());
        e.setCreatedAt(Instant.now());
        e.setUpdatedAt(Instant.now());
        return e;
    }

    public static DeploymentRequest deployment(Organization org, Environment env, User actor, DeploymentStatus status) {
        DeploymentRequest d = DeploymentRequest.builder()
                .serviceName("orders-api")
                .version("1.2.3")
                .commitSha("abc123")
                .status(status)
                .startedAt(Instant.now().minusSeconds(60))
                .organization(org)
                .environment(env)
                .triggeredBy(actor)
                .build();
        d.setId(UUID.randomUUID());
        d.setCreatedAt(Instant.now());
        d.setUpdatedAt(Instant.now());
        return d;
    }
}
