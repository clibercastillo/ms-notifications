package com.utp.ms_notifications.service;

import com.utp.ms_notifications.client.UserDirectoryClient;
import com.utp.ms_notifications.dto.BookingEvent;
import com.utp.ms_notifications.dto.NotificationPageResponse;
import com.utp.ms_notifications.entity.Notification;
import com.utp.ms_notifications.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private UserDirectoryClient userDirectoryClient;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    void processBookingEvent_shouldSaveAndSendEmailForConfirmed() {
        BookingEvent event = new BookingEvent(
                10L, "usuario@utp.edu.pe", 3L,
                LocalDate.of(2026, 12, 15), LocalTime.of(18, 0), "CONFIRMED"
        );

        notificationService.processBookingEvent(event);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getMessage()).contains("fue confirmada");
        verify(emailService).sendEmail(eq("usuario@utp.edu.pe"), anyString(), contains("fue confirmada"));
        verifyNoInteractions(userDirectoryClient);
    }

    @Test
    void processBookingEvent_shouldBroadcastCancellationExcludingOwner() {
        BookingEvent event = new BookingEvent(
                11L, "owner@utp.edu.pe", 5L,
                LocalDate.of(2026, 12, 16), LocalTime.of(19, 0), "CANCELLED"
        );

        when(userDirectoryClient.getAllEmails())
                .thenReturn(List.of("owner@utp.edu.pe", "otro1@utp.edu.pe", "otro2@utp.edu.pe"));

        notificationService.processBookingEvent(event);

        verify(notificationRepository, times(3)).save(any(Notification.class));
        verify(emailService).sendEmail(eq("owner@utp.edu.pe"), anyString(), contains("cancelada"));
        verify(emailService).sendEmail(eq("otro1@utp.edu.pe"), contains("Horario disponible"), contains("Se liberó un horario"));
        verify(emailService).sendEmail(eq("otro2@utp.edu.pe"), contains("Horario disponible"), contains("Se liberó un horario"));
    }

    @Test
    void findMyNotificationsPage_shouldClampPageAndSize() {
        Notification n = Notification.builder()
                .id(1L)
                .bookingId(10L)
                .userEmail("usuario@utp.edu.pe")
                .message("Hola")
                .channel("EMAIL")
                .createdAt(LocalDateTime.now())
                .read(false)
                .build();

        Page<Notification> pageResult = new PageImpl<>(List.of(n), PageRequest.of(0, 20), 1);
        when(notificationRepository.findByUserEmailOrderByCreatedAtDescIdDesc(eq("usuario@utp.edu.pe"), eq(PageRequest.of(0, 20))))
                .thenReturn(pageResult);
        when(notificationRepository.countByUserEmailAndReadFalse("usuario@utp.edu.pe")).thenReturn(1L);

        NotificationPageResponse response = notificationService.findMyNotificationsPage("usuario@utp.edu.pe", -3, 100);

        assertThat(response.getContent()).hasSize(1);
        assertThat(response.getUnreadCount()).isEqualTo(1L);
    }

    @Test
    void markAsReadAndMarkAllAsRead_shouldDelegateToRepository() {
        notificationService.markAsRead(5L, "usuario@utp.edu.pe");
        notificationService.markAllAsRead("usuario@utp.edu.pe");

        verify(notificationRepository).markAsRead(5L, "usuario@utp.edu.pe");
        verify(notificationRepository).markAllAsRead("usuario@utp.edu.pe");
    }
}
