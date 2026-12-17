package com.localready.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.ForbiddenException;
import com.localready.shared.security.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class OrganizationUserServiceTest {

    private static final CurrentUser BUYER = new CurrentUser(4L, UserRole.BUYER, 30L);
    private static final CurrentUser SUPPLIER = new CurrentUser(1L, UserRole.SUPPLIER, 10L);

    @Mock UserRepository users;
    @Mock OrganizationRepository organizations;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks OrganizationUserService service;

    @Test
    void buyerAddsReviewerToOwnCompany() {
        Organization company = new Organization("Anadolu Makina", OrganizationType.BUYER);
        when(organizations.getReferenceById(30L)).thenReturn(company);
        when(passwordEncoder.encode("gizli-sifre")).thenReturn("bcrypt-hash");
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        User reviewer = service.addReviewer(BUYER, "  Ayse.Yilmaz@Anadolu.COM ", " Ayşe Yılmaz ", "gizli-sifre");

        assertThat(reviewer.getRole()).isEqualTo(Role.REVIEWER);
        assertThat(reviewer.getOrganization()).isSameAs(company);
        assertThat(reviewer.getEmail()).isEqualTo("ayse.yilmaz@anadolu.com");
        assertThat(reviewer.getFullName()).isEqualTo("Ayşe Yılmaz");
        assertThat(reviewer.getPasswordHash()).isEqualTo("bcrypt-hash"); // never the plain password
    }

    @Test
    void onlyBuyerMayAddReviewers() {
        assertThatThrownBy(() -> service.addReviewer(SUPPLIER, "x@y.com", "X", "12345678"))
                .isInstanceOf(ForbiddenException.class);
        verify(users, never()).save(any());
    }

    @Test
    void emailMustBeFree() {
        when(users.existsByEmail("ayse@anadolu.com")).thenReturn(true);

        assertThatThrownBy(() -> service.addReviewer(BUYER, "AYSE@anadolu.com", "Ayşe", "12345678"))
                .isInstanceOf(EmailAlreadyUsedException.class);
        verify(users, never()).save(any());
    }

    @Test
    void emailIsLowerCasedWithoutTurkishDotlessI() {
        assertThat(Emails.normalize(" ILKER@ISTANBUL.COM ")).isEqualTo("ilker@istanbul.com");
    }
}
