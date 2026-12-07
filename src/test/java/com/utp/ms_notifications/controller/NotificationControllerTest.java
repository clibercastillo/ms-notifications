package com.utp.ms_notifications.controller;

import com.utp.ms_notifications.dto.NotificationPageResponse;
import com.utp.ms_notifications.dto.NotificationResponse;
import com.utp.ms_notifications.service.NotificationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    private MockMvc mockMvc;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private NotificationController notificationController;

    private static final String USER_EMAIL = "usuario@utp.edu.pe";

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(notificationController).build();
        var auth = new UsernamePasswordAuthenticationToken(USER_EMAIL, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void clearAuth() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldListMyNotifications() throws Exception {
        NotificationResponse response = new NotificationResponse(
                1L, 10L, "Reserva confirmada", "EMAIL", LocalDateTime.now(), false
        );
        when(notificationService.findMyNotifications(USER_EMAIL)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/notifications/mine"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].message").value("Reserva confirmada"));
    }

    @Test
    void shouldListMyNotificationsPage() throws Exception {
        NotificationPageResponse page = new NotificationPageResponse(List.of(), 0, 5, 0, 0, 2L);
        when(notificationService.findMyNotificationsPage(USER_EMAIL, 0, 5)).thenReturn(page);

        mockMvc.perform(get("/api/notifications/page"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(2));
    }

    @Test
    void shouldReturnUnreadCount() throws Exception {
        when(notificationService.countUnread(USER_EMAIL)).thenReturn(4L);

        mockMvc.perform(get("/api/notifications/unread-count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(4));
    }

    @Test
    void shouldMarkAsReadAndMarkAllAsRead() throws Exception {
        mockMvc.perform(patch("/api/notifications/{id}/read", 7L))
                .andExpect(status().isNoContent());

        mockMvc.perform(patch("/api/notifications/read-all"))
                .andExpect(status().isNoContent());

        verify(notificationService).markAsRead(7L, USER_EMAIL);
        verify(notificationService).markAllAsRead(USER_EMAIL);
    }
}
