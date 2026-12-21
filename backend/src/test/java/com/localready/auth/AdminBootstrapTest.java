package com.localready.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.localready.organization.Role;
import com.localready.organization.User;
import com.localready.organization.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapTest {

    @Mock UserRepository users;
    @Mock PasswordEncoder passwordEncoder;

    @Test
    void createsAdminWhenThereIsNone() {
        when(users.existsByRole(Role.ADMIN)).thenReturn(false);
        when(passwordEncoder.encode("localready-admin-demo")).thenReturn("bcrypt-hash");
        var bootstrap = new AdminBootstrap(users, passwordEncoder, "Admin@LocalReady.local", "localready-admin-demo");

        assertThat(bootstrap.createAdminIfMissing()).isTrue();

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.getValue().getOrganization()).isNull();
        assertThat(saved.getValue().getEmail()).isEqualTo("admin@localready.local");
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("bcrypt-hash");
    }

    @Test
    void doesNothingWhenAnAdminExists() {
        when(users.existsByRole(Role.ADMIN)).thenReturn(true);
        var bootstrap = new AdminBootstrap(users, passwordEncoder, "admin@localready.local", "localready-admin-demo");

        assertThat(bootstrap.createAdminIfMissing()).isFalse();
        verify(users, never()).save(any());
    }

    @Test
    void doesNothingWithoutPassword() {
        var bootstrap = new AdminBootstrap(users, passwordEncoder, "admin@localready.local", "");

        assertThat(bootstrap.createAdminIfMissing()).isFalse();
        verify(users, never()).save(any());
    }

    @Test
    void refusesAShortAdminPassword() {
        when(users.existsByRole(Role.ADMIN)).thenReturn(false);
        var bootstrap = new AdminBootstrap(users, passwordEncoder, "admin@localready.local", "admin12345"); // 10

        assertThatThrownBy(bootstrap::createAdminIfMissing)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_PASSWORD");
        verify(users, never()).save(any());
    }
}
