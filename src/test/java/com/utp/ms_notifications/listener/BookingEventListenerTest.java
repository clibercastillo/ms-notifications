package com.utp.ms_notifications.listener;

import com.utp.ms_notifications.dto.BookingEvent;
import com.utp.ms_notifications.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class BookingEventListenerTest {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private BookingEventListener listener;

    @Test
    void onBookingEvent_shouldDelegateToNotificationService() {
        BookingEvent event = new BookingEvent(
                1L, "usuario@utp.edu.pe", 2L,
                LocalDate.of(2026, 12, 20), LocalTime.of(10, 0), "PENDING"
        );

        listener.onBookingEvent(event);

        verify(notificationService).processBookingEvent(event);
    }
}
