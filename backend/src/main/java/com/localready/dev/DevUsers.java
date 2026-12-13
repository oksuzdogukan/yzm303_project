package com.localready.dev;

import java.util.List;

import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.UserRole;

/** Demo users. Organization ids match {@link DevData}. */
final class DevUsers {

    private DevUsers() {
    }

    record DevUser(String label, CurrentUser user) {

        /** Value of the X-Dev-User header, e.g. "SUPPLIER:1:10". */
        String header() {
            return user.role() + ":" + user.userId() + ":" + (user.organizationId() == null ? "" : user.organizationId());
        }
    }

    static final List<DevUser> ALL = List.of(
            new DevUser("Supplier — Yıldız Kaynak", new CurrentUser(1L, UserRole.SUPPLIER, DevData.YILDIZ)),
            new DevUser("Supplier — Demir Metal", new CurrentUser(2L, UserRole.SUPPLIER, DevData.DEMIR)),
            new DevUser("Supplier — Cam Boya", new CurrentUser(3L, UserRole.SUPPLIER, DevData.CAM)),
            new DevUser("Buyer — Anadolu Makina", new CurrentUser(4L, UserRole.BUYER, DevData.BUYER)),
            new DevUser("Reviewer — Anadolu Makina", new CurrentUser(5L, UserRole.REVIEWER, DevData.BUYER)),
            new DevUser("Admin", new CurrentUser(6L, UserRole.ADMIN, null)));
}
