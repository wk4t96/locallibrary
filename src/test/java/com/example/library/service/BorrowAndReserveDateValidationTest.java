package com.example.library.service;

import com.example.library.model.BookInstanceModel;
import com.example.library.model.BookModel;
import com.example.library.model.ReservationModel;
import com.example.library.model.UserModel;
import com.example.library.repository.BookInstanceRepository;
import com.example.library.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BorrowAndReserveDateValidationTest {

    @Mock
    private BookInstanceRepository bookInstanceRepository;

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private BookInstanceService bookInstanceServiceForReservation;

    @InjectMocks
    private BookInstanceService bookInstanceService;

    @InjectMocks
    private ReservationService reservationService;

    private UserModel user;
    private BookInstanceModel availableInstance;

    @BeforeEach
    void setUp() {
        user = new UserModel();
        user.setId(1L);
        user.setUsername("user0001");

        BookModel book = new BookModel();
        book.setId(10L);
        book.setTitle("Test Book");

        availableInstance = new BookInstanceModel();
        availableInstance.setId("inst-1");
        availableInstance.setStatus("a");
        availableInstance.setBook(book);
    }

    @Test
    void borrowBook_whenDueBackBeforeToday_throwsDateError() {
        LocalDate yesterday = LocalDate.now().minusDays(1);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> bookInstanceService.borrowBook("inst-1", user, yesterday, "borrow"));

        assertEquals("錯誤：日期應為今日之後(包含)。", ex.getMessage());
        verify(bookInstanceRepository, never()).save(any());
    }

    @Test
    void borrowBook_whenDueBackIsToday_succeeds() {
        LocalDate today = LocalDate.now();
        when(bookInstanceRepository.findById("inst-1")).thenReturn(Optional.of(availableInstance));
        when(bookInstanceRepository.findBorrowedOrReservedByUser(user)).thenReturn(List.of());

        bookInstanceService.borrowBook("inst-1", user, today, "borrow");

        assertEquals("o", availableInstance.getStatus());
        assertEquals(today, availableInstance.getDueBack());
        verify(bookInstanceRepository).save(availableInstance);
    }

    @Test
    void borrowBook_whenDueBackIsFuture_succeeds() {
        LocalDate nextWeek = LocalDate.now().plusDays(7);
        when(bookInstanceRepository.findById("inst-1")).thenReturn(Optional.of(availableInstance));
        when(bookInstanceRepository.findBorrowedOrReservedByUser(user)).thenReturn(List.of());

        bookInstanceService.borrowBook("inst-1", user, nextWeek, "borrow");

        assertEquals("o", availableInstance.getStatus());
        assertEquals(nextWeek, availableInstance.getDueBack());
        verify(bookInstanceRepository).save(availableInstance);
    }

    @Test
    void reserveBook_whenReserveDateBeforeToday_throwsDateError() {
        LocalDate yesterday = LocalDate.now().minusDays(1);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> reservationService.reserveBook("inst-1", user, yesterday));

        assertEquals("錯誤：日期應為今日之後(包含)。", ex.getMessage());
        verify(reservationRepository, never()).save(any(ReservationModel.class));
    }

    @Test
    void reserveBook_whenReserveDateIsToday_succeeds() {
        LocalDate today = LocalDate.now();
        when(bookInstanceRepository.findById("inst-1")).thenReturn(Optional.of(availableInstance));
        when(reservationRepository.findByBookInstanceId("inst-1")).thenReturn(Optional.empty());

        reservationService.reserveBook("inst-1", user, today);

        assertEquals(today, availableInstance.getDueBack());
        verify(reservationRepository).save(any(ReservationModel.class));
        verify(bookInstanceRepository).save(availableInstance);
    }

    @Test
    void reserveBook_whenReserveDateIsFuture_succeeds() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        when(bookInstanceRepository.findById("inst-1")).thenReturn(Optional.of(availableInstance));
        when(reservationRepository.findByBookInstanceId("inst-1")).thenReturn(Optional.empty());

        reservationService.reserveBook("inst-1", user, tomorrow);

        assertEquals(tomorrow, availableInstance.getDueBack());
        verify(reservationRepository).save(any(ReservationModel.class));
        verify(bookInstanceRepository).save(availableInstance);
    }
}
