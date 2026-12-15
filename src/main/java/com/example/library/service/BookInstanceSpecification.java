package com.example.library.service;

import com.example.library.model.BookInstanceModel;
import com.example.library.model.BookModel;
import com.example.library.model.ReservationModel;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Builds dynamic JPA Specifications for filtering and cross-page sorting of BookInstanceModel.
 */
public final class BookInstanceSpecification {

    public static final Set<String> VALID_SORT_FIELDS = Set.of("id", "title", "imprint", "status", "dueDay");

    private BookInstanceSpecification() {
    }

    public static String normalizeSortField(String sortField) {
        if (sortField != null && VALID_SORT_FIELDS.contains(sortField)) {
            return sortField;
        }
        return null;
    }

    public static String normalizeSortDir(String sortDir) {
        if ("desc".equalsIgnoreCase(sortDir)) {
            return "desc";
        }
        if ("asc".equalsIgnoreCase(sortDir)) {
            return "asc";
        }
        return null;
    }

    public static Specification<BookInstanceModel> filterAndSort(String search, String sortField, String sortDir) {
        return filterAndSort(null, search, sortField, sortDir);
    }

    public static Specification<BookInstanceModel> filterBorrowedOrReserved(
            String tab, String search, String sortField, String sortDir) {
        String normalizedTab = "reserved".equals(tab) ? "reserved" : "borrowed";
        return filterAndSort(normalizedTab, search, sortField, sortDir);
    }

    private static Specification<BookInstanceModel> filterAndSort(
            String tab, String search, String sortField, String sortDir) {
        final String normalizedSearch = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
        final String normalizedField = normalizeSortField(sortField);
        final boolean isAsc = !"desc".equalsIgnoreCase(sortDir);
        final boolean isBorrowedTab = "borrowed".equals(tab);
        final boolean isReservedTab = "reserved".equals(tab);

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            boolean isCountQuery = Long.class.equals(query.getResultType())
                    || long.class.equals(query.getResultType());

            Join<BookInstanceModel, BookModel> bookJoin = null;
            if (normalizedSearch != null || (!isCountQuery && "title".equals(normalizedField))) {
                bookJoin = root.join("book", JoinType.LEFT);
            }

            boolean needsReservationJoin = isReservedTab
                    || (!isCountQuery && ("status".equals(normalizedField) || "dueDay".equals(normalizedField)));
            Join<BookInstanceModel, ReservationModel> resJoin = needsReservationJoin
                    ? root.join("reservation", JoinType.LEFT)
                    : null;

            if (isBorrowedTab) {
                predicates.add(cb.equal(root.get("status"), "o"));
            } else if (isReservedTab && resJoin != null) {
                predicates.add(cb.isNotNull(resJoin.get("id")));
            }

            if (normalizedSearch != null && bookJoin != null) {
                predicates.add(cb.like(cb.lower(bookJoin.get("title")),
                        "%" + normalizedSearch.toLowerCase() + "%"));
            }

            if (!isCountQuery && normalizedField != null) {
                List<Order> orders = new ArrayList<>();
                switch (normalizedField) {
                    case "id" -> {
                        Expression<String> idExpr = root.get("id");
                        orders.add(isAsc ? cb.asc(idExpr) : cb.desc(idExpr));
                    }
                    case "title" -> {
                        Expression<String> titleExpr = bookJoin.get("title");
                        orders.add(isAsc ? cb.asc(titleExpr) : cb.desc(titleExpr));
                    }
                    case "imprint" -> {
                        Expression<String> imprintExpr = root.get("imprint");
                        orders.add(isAsc ? cb.asc(imprintExpr) : cb.desc(imprintExpr));
                    }
                    case "status" -> {
                        Expression<String> statusPath = root.get("status");
                        Expression<String> statusExpr = cb.<String>selectCase()
                                .when(cb.and(cb.equal(statusPath, "a"), cb.isNull(resJoin.get("id"))), "Available")
                                .when(cb.and(cb.equal(statusPath, "d"), cb.isNull(resJoin.get("id"))), "Maintenance")
                                .when(cb.and(cb.equal(statusPath, "d"), cb.isNotNull(resJoin.get("id"))),
                                        "Maintenance Reserved")
                                .when(cb.and(cb.equal(statusPath, "o"), cb.isNull(resJoin.get("id"))), "On loan")
                                .when(cb.and(cb.equal(statusPath, "o"), cb.isNotNull(resJoin.get("id"))),
                                        "On loan Reserved")
                                .when(cb.isNotNull(resJoin.get("id")), "Reserved")
                                .otherwise(statusPath);
                        orders.add(isAsc ? cb.asc(statusExpr) : cb.desc(statusExpr));
                    }
                    case "dueDay" -> {
                        Expression<LocalDate> dueBackPath = root.get("dueBack");
                        Expression<LocalDate> reserveDatePath = resJoin.get("reserveDate");
                        Expression<LocalDate> dueDayExpr = cb.<LocalDate>selectCase()
                                .when(cb.or(cb.equal(root.get("status"), "o"), cb.equal(root.get("status"), "d")),
                                        dueBackPath)
                                .when(cb.isNotNull(resJoin.get("id")), reserveDatePath)
                                .otherwise(cb.nullLiteral(LocalDate.class));
                        Expression<Integer> nullOrderExpr = cb.<Integer>selectCase()
                                .when(cb.isNull(dueDayExpr), 1)
                                .otherwise(0);
                        orders.add(cb.asc(nullOrderExpr));
                        orders.add(isAsc ? cb.asc(dueDayExpr) : cb.desc(dueDayExpr));
                    }
                    default -> {
                    }
                }
                if (!"id".equals(normalizedField)) {
                    orders.add(cb.asc(root.get("id")));
                }
                query.orderBy(orders);
            }

            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
