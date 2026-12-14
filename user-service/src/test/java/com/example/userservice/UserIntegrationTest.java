package com.example.userservice;

import com.example.userservice.controller.UserController;
import com.example.userservice.entity.User;
import com.example.userservice.service.UserService;
import com.example.userservice.exception.DuplicateEmailException;
import com.example.userservice.exception.UserNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
class UserIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @MockitoBean private UserService userService;

    @Test
    void shouldCreateAndFetchUser() throws Exception {
        LocalDateTime createdAt = LocalDateTime.parse("2026-01-01T10:00:00");
        User saved = new User();
        saved.setId(1L);
        saved.setName("Rahul");
        saved.setEmail("rahul@example.com");
        saved.setPhoneNumber("9876543210");
        saved.setCreatedAt(createdAt);
        when(userService.createUser(any(User.class))).thenReturn(saved);
        when(userService.getUserById(1L)).thenReturn(saved);

        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Rahul","email":"rahul@example.com","phoneNumber":"9876543210","id":99,"createdAt":"2000-01-01T00:00:00"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.createdAt").value("2026-01-01T10:00:00"));

        mockMvc.perform(get("/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Rahul"))
                .andExpect(jsonPath("$.email").value("rahul@example.com"));
    }

    @Test
    void invalidCreateReturns400() throws Exception {
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","email":"bad","phoneNumber":""}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownUserReturns404() throws Exception {
        when(userService.getUserById(999L)).thenThrow(new UserNotFoundException(999L));
        mockMvc.perform(get("/users/999")).andExpect(status().isNotFound());
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        when(userService.createUser(any(User.class))).thenThrow(new DuplicateEmailException());
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Rahul","email":"rahul@example.com","phoneNumber":"9876543210"}
                                """))
                .andExpect(status().isConflict());
    }
}
