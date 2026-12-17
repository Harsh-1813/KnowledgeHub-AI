package com.knowledgehub.users.controller;

import com.knowledgehub.auth.security.CustomUserDetails;
import com.knowledgehub.auth.security.CustomUserDetailsService;
import com.knowledgehub.auth.security.JwtAuthenticationFilter;
import com.knowledgehub.users.Role;
import com.knowledgehub.users.entity.User;
import com.knowledgehub.users.dto.CurrentUserResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = UserController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = JwtAuthenticationFilter.class
        )
)
@AutoConfigureMockMvc(addFilters = false)
@Import(UserControllerTest.MethodSecurityTestConfig.class)
class UserControllerTest {
    @Autowired
    private MockMvc mockMvc;

    private CustomUserDetails createUserDetails() {
        User user = User.create(
                "Harsh",
                "harsh.test@example.com",
                "encoded-password",
                Role.USER
        );

        return new CustomUserDetails(user);
    }

    @Test
    void shouldReturnCurrentAuthenticatedUser() throws Exception {

        CustomUserDetails userDetails = createUserDetails();

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );

        mockMvc.perform(
                        get("/api/v1/users/me")
                                .principal(authentication)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Harsh"))
                .andExpect(jsonPath("$.email").value("harsh.test@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableMethodSecurity
    static class MethodSecurityTestConfig {
    }

    @Test
    void shouldRejectUserRoleFromAdminEndpoint() throws Exception {

        CustomUserDetails userDetails = createUserDetails();

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        try {
            mockMvc.perform(get("/api/v1/users/admin"))
                    .andExpect(status().isForbidden());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }


    @Test
    void shouldAllowAdminRoleToAccessAdminEndpoint() throws Exception {

        User adminUser = User.create(
                "Admin",
                "admin.test@example.com",
                "encoded-password",
                Role.ADMIN
        );

        CustomUserDetails userDetails = new CustomUserDetails(adminUser);

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        try {
            mockMvc.perform(get("/api/v1/users/admin"))
                    .andExpect(status().isOk());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}

