package com.localready.organization;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.localready.TestcontainersConfiguration;
import com.localready.notification.channel.Recipient;
import com.localready.notification.port.RecipientDirectory;

/** The real RecipientDirectory against PostgreSQL (not the dev profile). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class OrganizationRecipientsTest {

    @Autowired RecipientDirectory recipients;
    @Autowired OrganizationRepository organizations;
    @Autowired UserRepository users;

    @Test
    void enabledUsersOfTheCompanyAreTheRecipients() {
        Organization buyer = organizations.save(new Organization("Anadolu Makina", OrganizationType.BUYER));
        Organization other = organizations.save(new Organization("Başka Firma", OrganizationType.BUYER));
        User owner = users.save(new User("buyer@anadolu.com", "hash", "Ayşe Yılmaz", Role.BUYER, buyer));
        User reviewer = users.save(new User("reviewer@anadolu.com", "hash", "Mehmet Kaya", Role.REVIEWER, buyer));
        User left = new User("left@anadolu.com", "hash", "Eski Çalışan", Role.REVIEWER, buyer);
        left.disable();
        users.save(left);
        users.save(new User("someone@baska.com", "hash", "Can Demir", Role.BUYER, other));

        List<Recipient> found = recipients.usersOf(buyer.getId());

        assertThat(found).containsExactly(
                new Recipient(owner.getId(), "buyer@anadolu.com"),
                new Recipient(reviewer.getId(), "reviewer@anadolu.com"));
    }

    @Test
    void companyWithoutUsersHasNoRecipients() {
        Organization supplier = organizations.save(new Organization("Yıldız Kaynak", OrganizationType.SUPPLIER));

        assertThat(recipients.usersOf(supplier.getId())).isEmpty();
    }
}
