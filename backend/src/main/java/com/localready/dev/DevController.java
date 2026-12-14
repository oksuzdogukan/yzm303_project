package com.localready.dev;

import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** DEV ONLY. Lists the demo users so the frontend can offer a user switcher. */
@RestController
@Profile("dev")
class DevController {

    record DevUserDto(String label, String role, String header) {
    }

    @GetMapping("/api/dev/users")
    List<DevUserDto> users() {
        return DevUsers.ALL.stream()
                .map(u -> new DevUserDto(u.label(), u.user().role().name(), u.header()))
                .toList();
    }
}
