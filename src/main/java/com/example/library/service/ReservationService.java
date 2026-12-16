package com.example.library.service;

import com.example.library.model.BookInstanceModel;
import com.example.library.model.ReservationModel;
import com.example.library.model.UserModel;
import com.example.library.repository.BookInstanceRepository;
import com.example.library.repository.ReservationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
public class ReservationService {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BookInstanceRepository bookInstanceRepository;

    @Autowired
    private BookInstanceService bookInstanceService;

    @Transactional
    public void reserveBook(String instanceId, UserModel borrower, LocalDate reserveDate) {
        LocalDate finalReserveDate = reserveDate != null ? reserveDate : LocalDate.now();
        BookInstanceService.validateDateNotBeforeToday(finalReserveDate);

        BookInstanceModel instance = bookInstanceRepository.findById(instanceId)
                .orElseThrow(() -> new RuntimeException("Book instance not found"));

        // 允許狀態為 'a' (Available), 'd' (Maintenance), 'o' (On loan) 的書籍進行預約
        if (!"a".equals(instance.getStatus()) && !"d".equals(instance.getStatus())
                && !"o".equals(instance.getStatus())) {
            throw new RuntimeException("Only available, maintenance, or on-loan books can be reserved.");
        }

        // 日期驗證：如果當前 dueBack 不為 null 且 >= finalReserveDate，則無法預約
        if (instance.getDueBack() != null && !instance.getDueBack().isBefore(finalReserveDate)) {
            throw new RuntimeException("預約日期必須在當前 Due Back 日期之後。\n當前 Due Back 日期：" + instance.getDueBack());
        }

        // 規則 1: 如果該 User 對某本書籍副本已有 on loan 狀態，則不允許預約該副本
        if ("o".equals(instance.getStatus()) && instance.getBorrower() != null
                && instance.getBorrower().getId().equals(borrower.getId())) {
            throw new RuntimeException("您目前正借閱此副本，無法預約同一個副本。");
        }

        // 規則 2: 檢查同一位 user 是否已經針對同一 Title 有重複的預約
        bookInstanceService.validateUserTitleLimit(borrower, instance, "reserve");

        // 檢查是否已有預約
        if (reservationRepository.findByBookInstanceId(instanceId).isPresent()) {
            throw new RuntimeException("This book copy already has a pending reservation.");
        }

        ReservationModel reservation = new ReservationModel();
        reservation.setId(UUID.randomUUID().toString());
        reservation.setBookInstance(instance);
        reservation.setBorrower(borrower);
        reservation.setReserveDate(finalReserveDate);

        reservationRepository.save(reservation);

        // 如果原本是可用狀態，且被預約了，我們可以考慮是否要把 status 留著 'a' 或是改別的。
        // 由於需求說顯示 On loan, Reserved，我們讓 status 維持原本的 (o, a, d)。
        // 只有在 UI 判斷 instance.reservation != null 時顯示 Reserved。

        // instance.setStatus("r"); // 移除這行
        // 如果原本是 'a'，預約日期同步到 dueBack 是合理的
        if ("a".equals(instance.getStatus())) {
            instance.setDueBack(reservation.getReserveDate());
        }
        bookInstanceRepository.save(instance);
    }

    @Transactional
    public void cancelReservation(String instanceId) {
        BookInstanceModel instance = bookInstanceRepository.findById(instanceId)
                .orElseThrow(() -> new RuntimeException("Book instance not found"));

        ReservationModel reservation = reservationRepository.findByBookInstanceId(instanceId)
                .orElseThrow(() -> new RuntimeException("No reservation found for this book instance"));

        reservationRepository.delete(reservation);
        instance.setReservation(null); // 重要：手動解除關聯，避免 Hibernate 嘗試 merge 已刪除的物件

        // 恢復邏輯：
        // 如果原本 status 是 'a' 且 dueBack 就是預約日期，則清空。
        // 如果 status 是 'o'，則保留 status 和原本的 dueBack。
        if ("a".equals(instance.getStatus())) {
            instance.setDueBack(null);
        }
        bookInstanceRepository.save(instance);
    }
}
