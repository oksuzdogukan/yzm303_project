package com.localready.organization;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.localready.TestcontainersConfiguration;
import com.localready.search.SearchQuery;
import com.localready.search.SearchService;
import com.localready.search.port.SupplierDirectory;
import com.localready.search.port.SupplierDirectory.SupplierProfile;

/** The real SupplierDirectory against PostgreSQL (not the dev profile). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class OrganizationSupplierDirectoryTest {

    @Autowired SupplierDirectory directory;
    @Autowired SearchService search;
    @Autowired OrganizationRepository organizations;

    @Test
    void listsSupplierCompaniesByNameAndNeverBuyers() {
        Organization yildiz = supplier("Yıldız Kaynak", "Welding", "Kocaeli");
        Organization demir = supplier("Demir Metal", null, null);
        organizations.save(new Organization("Anadolu Makina", OrganizationType.BUYER));

        assertThat(directory.allSuppliers())
                .filteredOn(p -> p.id() == yildiz.getId() || p.id() == demir.getId())
                .containsExactly(
                        new SupplierProfile(demir.getId(), "Demir Metal", null, null),
                        new SupplierProfile(yildiz.getId(), "Yıldız Kaynak", "Welding", "Kocaeli"));
        assertThat(directory.allSuppliers()).extracting(SupplierProfile::name).doesNotContain("Anadolu Makina");
    }

    @Test
    void findsASupplierButNotABuyer() {
        Organization demir = supplier("Demir Metal", "Welding", "Konya");
        Organization buyer = organizations.save(new Organization("Anadolu Makina", OrganizationType.BUYER));

        assertThat(directory.find(demir.getId()))
                .contains(new SupplierProfile(demir.getId(), "Demir Metal", "Welding", "Konya"));
        assertThat(directory.find(buyer.getId())).isEmpty();
        assertThat(directory.find(-1L)).isEmpty();
    }

    @Test
    void searchFindsSuppliersBySectorAndCity() {
        Organization demir = supplier("Demir Metal", "Welding", "Konya");
        supplier("Cam Ambalaj", "Packaging", "Konya");

        var matches = search.search(new SearchQuery(null, "welding", "konya", null, null), null);

        assertThat(matches).extracting("supplierId").contains(demir.getId());
        assertThat(matches).extracting("name").doesNotContain("Cam Ambalaj");
    }

    private Organization supplier(String name, String sector, String city) {
        Organization company = new Organization(name, OrganizationType.SUPPLIER);
        company.updateProfile(name, sector, city, null, null);
        return organizations.save(company);
    }
}
