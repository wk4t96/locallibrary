package com.example.library.service;

import com.example.library.model.BookInstanceModel;
import com.example.library.model.UserModel;
import com.example.library.repository.BookInstanceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class BookInstanceService {

    @Autowired
    private BookInstanceRepository bookInstanceRepository;

    @Autowired
    private com.example.library.repository.ReservationRepository reservationRepository;

    public org.springframework.data.domain.Page<BookInstanceModel> getBookInstances(
            String search, String sortField, String sortDir, org.springframework.data.domain.Pageable pageable) {
        return bookInstanceRepository.findAll(
                BookInstanceSpecification.filterAndSort(search, sortField, sortDir), pageable);
    }

    public org.springframework.data.domain.Page<BookInstanceModel> getBorrowedOrReservedInstances(
            String tab, String search, String sortField, String sortDir,
            org.springframework.data.domain.Pageable pageable) {
        return bookInstanceRepository.findAll(
                BookInstanceSpecification.filterBorrowedOrReserved(tab, search, sortField, sortDir), pageable);
    }

    // 檢查同一位 user 是否已經針對同一 Title 有重複的借閱或預約 (分開計算)
    public void validateUserTitleLimit(UserModel borrower, BookInstanceModel instance, String action) {
        java.util.List<BookInstanceModel> userInstances = bookInstanceRepository.findBorrowedOrReservedByUser(borrower);

        if ("borrow".equals(action)) {
            boolean alreadyBorrowedTitle = userInstances.stream()
                    .anyMatch(i -> i.getBorrower() != null
                            && i.getBorrower().getId().equals(borrower.getId())
                            && i.getBook().getId().equals(instance.getBook().getId())
                            && !i.getId().equals(instance.getId()));
            if (alreadyBorrowedTitle) {
                throw new RuntimeException("您已經借閱過這本書了。每位使用者對同名的書籍僅能借閱其中一本。");
            }
        } else if ("reserve".equals(action)) {
            boolean alreadyReservedTitle = userInstances.stream()
                    .anyMatch(i -> i.getReservation() != null
                            && i.getReservation().getBorrower().getId().equals(borrower.getId())
                            && i.getBook().getId().equals(instance.getBook().getId())
                            && !i.getId().equals(instance.getId()));
            if (alreadyReservedTitle) {
                throw new RuntimeException("您已經預約過這本書了。\n每位使用者對同名的書籍僅能預約其中一本。");
            }
        }
    }

    public static final String DATE_BEFORE_TODAY_ERROR = "錯誤：日期應為今日之後(包含)。";

    public static void validateDateNotBeforeToday(LocalDate date) {
        if (date != null && date.isBefore(LocalDate.now())) {
            throw new RuntimeException(DATE_BEFORE_TODAY_ERROR);
        }
    }

    @Transactional
    public void borrowBook(String instanceId, UserModel borrower, LocalDate dueBack, String actionType) {
        LocalDate finalDueBack = dueBack != null ? dueBack : LocalDate.now().plusWeeks(2);
        validateDateNotBeforeToday(finalDueBack);

        BookInstanceModel instance = bookInstanceRepository.findById(instanceId)
                .orElseThrow(() -> new RuntimeException("Book instance not found"));

        if (!"a".equals(instance.getStatus()) && !"r".equals(instance.getStatus())) {
            throw new RuntimeException("Book is not available for borrowing");
        }

        // 檢查同一位 user 是否已經針對同一 Title 有重複的借閱 (排除當前這本副本)
        validateUserTitleLimit(borrower, instance, "borrow");

        instance.setStatus("o"); // On loan
        instance.setBorrower(borrower);

        // 如果有預約，處理預約邏輯
        if (instance.getReservation() != null) {
            com.example.library.model.ReservationModel reservation = instance.getReservation();
            boolean isReserver = reservation.getBorrower().getId().equals(borrower.getId());

            if ("issue".equals(actionType)) {
                // 嚴格模式：如果是 Issue 操作，必須是預約者
                if (!isReserver) {
                    throw new RuntimeException("非此預約者");
                }
                // 履行預約，刪除預約記錄
                reservationRepository.delete(reservation);
                instance.setReservation(null);
            } else {
                // 一般 Borrow 模式
                if (isReserver) {
                    // 如果借閱者恰好是預約者，視為履行預約
                    reservationRepository.delete(reservation);
                    instance.setReservation(null);
                } else {
                    // 如果借閱者不是預約者，為臨時借閱，應還日期必須在預約日期之前
                    LocalDate reserveDate = reservation.getReserveDate();
                    if (!finalDueBack.isBefore(reserveDate)) {
                        throw new RuntimeException("借書應還日期必須在預約日期 (" + reserveDate + ") 之前。");
                    }
                }
            }
        } else if ("issue".equals(actionType)) {
            // 如果沒有預約卻傳入 issue，視為異常操作
            throw new RuntimeException("此書目目前無預約記錄，無法執行 Issue 操作。");
        }

        instance.setDueBack(finalDueBack);
        bookInstanceRepository.save(instance);
    }

    @Transactional
    public void returnBook(String instanceId) {
        BookInstanceModel instance = bookInstanceRepository.findById(instanceId)
                .orElseThrow(() -> new RuntimeException("Book instance not found"));

        instance.setStatus("a"); // Available
        instance.setBorrower(null);

        // 如果有人預約，歸還後應顯示預約日期
        if (instance.getReservation() != null) {
            instance.setDueBack(instance.getReservation().getReserveDate());
        } else {
            instance.setDueBack(null);
        }

        bookInstanceRepository.save(instance);
    }

    public java.util.List<BookInstanceModel> getBorrowedBooksByUser(UserModel user) {
        return bookInstanceRepository.findBorrowedOrReservedByUser(user);
    }

    public java.util.List<BookInstanceModel> getAllBorrowedBooks() {
        return bookInstanceRepository.findByStatus("o");
    }

    @Transactional
    public void updateStatus(String instanceId, String status, LocalDate dueBack) {
        BookInstanceModel instance = bookInstanceRepository.findById(instanceId)
                .orElseThrow(() -> new RuntimeException("Book instance not found"));

        instance.setStatus(status);

        if ("a".equals(status) || "d".equals(status)) {
            // If Available or Maintenance, clear borrower information
            instance.setBorrower(null);
            if ("a".equals(status)) {
                instance.setDueBack(null);
            } else {
                instance.setDueBack(dueBack);
            }
        } else {
            // For other statuses (though UI is restricted), update dueBack if provided
            instance.setDueBack(dueBack);
        }
        bookInstanceRepository.save(instance);
    }
}
