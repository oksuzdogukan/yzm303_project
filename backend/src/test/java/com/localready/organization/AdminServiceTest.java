package com.localready.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import com.localready.organization.AdminService.CompanyView;
import com.localready.organization.AdminService.UserView;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.ForbiddenException;
import com.localready.shared.security.UserRole;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    private static final CurrentUser ADMIN = new CurrentUser(1L, UserRole.ADMIN, null);
    private static final CurrentUser BUYER = new CurrentUser(4L, UserRole.BUYER, 30L);

    @Mock OrganizationRepository organizations;
    @Mock UserRepository users;
    @InjectMocks AdminService service;

    private static Organization company(long id, String name, OrganizationType type) {
        Organization company = new Organization(name, type);
        ReflectionTestUtils.setField(company, "id", id);
        return company;
    }

    private static User user(long id, Role role, Organization company) {
        User user = new User("u" + id + "@x.com", "hash", "User " + id, role, company);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    @Test
    void onlyTheAdminMayLookOrChange() {
        assertThatThrownBy(() -> service.users(BUYER)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.companies(BUYER)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.setEnabled(BUYER, 7L, false)).isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(users, organizations);
    }

    @Test
    void companiesComeWithTheirNumberOfUsers() {
        Organization abc = company(10L, "ABC Kaynak", OrganizationType.SUPPLIER);
        Organization anadolu = company(30L, "Anadolu Makina", OrganizationType.BUYER);
        when(organizations.findAll(any(Sort.class))).thenReturn(List.of(abc, anadolu));
        when(users.findAll()).thenReturn(List.of(
                user(2L, Role.SUPPLIER, abc),
                user(4L, Role.BUYER, anadolu), user(5L, Role.REVIEWER, anadolu),
                user(1L, Role.ADMIN, null)));

        List<CompanyView> companies = service.companies(ADMIN);

        assertThat(companies).extracting(CompanyView::name, CompanyView::userCount)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("ABC Kaynak", 1L),
                        org.assertj.core.groups.Tuple.tuple("Anadolu Makina", 2L));
    }

    @Test
    void usersShowTheirCompanyButNoPasswordHash() {
        Organization abc = company(10L, "ABC Kaynak", OrganizationType.SUPPLIER);
        when(users.findAll(any(Sort.class))).thenReturn(List.of(user(1L, Role.ADMIN, null), user(2L, Role.SUPPLIER, abc)));

        List<UserView> all = service.users(ADMIN);

        assertThat(all.get(0).organizationName()).isNull();
        assertThat(all.get(1).organizationName()).isEqualTo("ABC Kaynak");
        assertThat(all.get(1).enabled()).isTrue();
        assertThat(UserView.class.getRecordComponents())
                .extracting(component -> component.getName())
                .doesNotContain("passwordHash");
    }

    @Test
    void disableAndEnableAUser() {
        User supplier = user(2L, Role.SUPPLIER, company(10L, "ABC Kaynak", OrganizationType.SUPPLIER));
        when(users.findById(2L)).thenReturn(Optional.of(supplier));

        assertThat(service.setEnabled(ADMIN, 2L, false).enabled()).isFalse();
        assertThat(supplier.isEnabled()).isFalse();

        assertThat(service.setEnabled(ADMIN, 2L, true).enabled()).isTrue();
        assertThat(supplier.isEnabled()).isTrue();
    }

    @Test
    void theAdminCannotDisableTheirOwnAccount() {
        assertThatThrownBy(() -> service.setEnabled(ADMIN, ADMIN.userId(), false))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(users);
    }

    @Test
    void unknownUserIsNotFound() {
        when(users.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.setEnabled(ADMIN, 99L, false))
                .isInstanceOf(UserNotFoundException.class);
    }
}
