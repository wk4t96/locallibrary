package com.example.library.service;

import com.example.library.model.BookInstanceModel;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookInstanceSpecificationTest {

    @Test
    void normalizeSortHelpers_validateAllowedFieldsAndDirections() {
        assertEquals("id", BookInstanceSpecification.normalizeSortField("id"));
        assertEquals("title", BookInstanceSpecification.normalizeSortField("title"));
        assertEquals("imprint", BookInstanceSpecification.normalizeSortField("imprint"));
        assertEquals("status", BookInstanceSpecification.normalizeSortField("status"));
        assertEquals("dueDay", BookInstanceSpecification.normalizeSortField("dueDay"));
        assertNull(BookInstanceSpecification.normalizeSortField("badField"));

        assertEquals("asc", BookInstanceSpecification.normalizeSortDir("ASC"));
        assertEquals("desc", BookInstanceSpecification.normalizeSortDir("desc"));
        assertNull(BookInstanceSpecification.normalizeSortDir("up"));
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Test
    void filterAndSort_titleAscWithSearch_usesLeftJoinAndTieBreaker() {
        List<String> events = new ArrayList<>();

        Path titlePath = interfaceProxy(Path.class, "titlePath");
        Path idPath = interfaceProxy(Path.class, "idPath");
        Join bookJoin = (Join) Proxy.newProxyInstance(
                Join.class.getClassLoader(),
                new Class<?>[] { Join.class },
                (proxy, method, args) -> {
                    if ("get".equals(method.getName()) && args != null && args.length == 1) {
                        events.add("bookJoin.get:" + args[0]);
                        return titlePath;
                    }
                    return null;
                });

        Root<BookInstanceModel> root = (Root<BookInstanceModel>) Proxy.newProxyInstance(
                Root.class.getClassLoader(),
                new Class<?>[] { Root.class },
                (proxy, method, args) -> {
                    if ("join".equals(method.getName()) && args != null && args.length == 2) {
                        events.add("root.join:" + args[0] + ":" + args[1]);
                        return bookJoin;
                    }
                    if ("get".equals(method.getName()) && args != null && args.length == 1) {
                        events.add("root.get:" + args[0]);
                        return idPath;
                    }
                    return null;
                });

        CriteriaQuery query = (CriteriaQuery) Proxy.newProxyInstance(
                CriteriaQuery.class.getClassLoader(),
                new Class<?>[] { CriteriaQuery.class },
                (proxy, method, args) -> {
                    if ("getResultType".equals(method.getName())) {
                        return BookInstanceModel.class;
                    }
                    if ("orderBy".equals(method.getName()) && args != null && args.length == 1 && args[0] instanceof List<?> list) {
                        events.add("query.orderBy.size:" + list.size());
                        return proxy;
                    }
                    return null;
                });

        CriteriaBuilder cb = (CriteriaBuilder) Proxy.newProxyInstance(
                CriteriaBuilder.class.getClassLoader(),
                new Class<?>[] { CriteriaBuilder.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "lower" -> interfaceProxy(Expression.class, "lower");
                    case "like" -> {
                        events.add("cb.like:" + args[1]);
                        yield interfaceProxy(Predicate.class, "like");
                    }
                    case "and" -> interfaceProxy(Predicate.class, "and");
                    case "asc" -> {
                        events.add("cb.asc:" + args[0]);
                        yield interfaceProxy(Order.class, "asc");
                    }
                    default -> null;
                });

        Specification<BookInstanceModel> spec = BookInstanceSpecification.filterAndSort(" 小王子 ", "title", "asc");
        Predicate result = spec.toPredicate(root, query, cb);

        assertEquals("and", result.toString());
        assertTrue(events.contains("root.join:book:" + JoinType.LEFT));
        assertTrue(events.contains("cb.like:%小王子%"));
        assertTrue(events.contains("cb.asc:titlePath"));
        assertTrue(events.contains("cb.asc:idPath"));
        assertTrue(events.contains("query.orderBy.size:2"));
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Test
    void filterAndSort_countQuery_skipsOrderByAndUnusedJoins() {
        List<String> events = new ArrayList<>();

        Root<BookInstanceModel> root = (Root<BookInstanceModel>) Proxy.newProxyInstance(
                Root.class.getClassLoader(),
                new Class<?>[] { Root.class },
                (proxy, method, args) -> {
                    events.add("root." + method.getName());
                    return null;
                });

        CriteriaQuery query = (CriteriaQuery) Proxy.newProxyInstance(
                CriteriaQuery.class.getClassLoader(),
                new Class<?>[] { CriteriaQuery.class },
                (proxy, method, args) -> {
                    if ("getResultType".equals(method.getName())) {
                        return Long.class;
                    }
                    events.add("query." + method.getName());
                    return proxy;
                });

        CriteriaBuilder cb = (CriteriaBuilder) Proxy.newProxyInstance(
                CriteriaBuilder.class.getClassLoader(),
                new Class<?>[] { CriteriaBuilder.class },
                (proxy, method, args) -> {
                    if ("conjunction".equals(method.getName())) {
                        return interfaceProxy(Predicate.class, "conjunction");
                    }
                    return null;
                });

        Specification<BookInstanceModel> spec = BookInstanceSpecification.filterAndSort(null, "status", "desc");
        Predicate result = spec.toPredicate(root, query, cb);

        assertEquals("conjunction", result.toString());
        assertTrue(events.isEmpty());
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Test
    void filterBorrowedOrReserved_borrowedTab_filtersStatusOnLoan() {
        List<String> events = new ArrayList<>();
        Path statusPath = interfaceProxy(Path.class, "statusPath");

        Root<BookInstanceModel> root = (Root<BookInstanceModel>) Proxy.newProxyInstance(
                Root.class.getClassLoader(),
                new Class<?>[] { Root.class },
                (proxy, method, args) -> {
                    if ("get".equals(method.getName()) && args != null && args.length == 1) {
                        events.add("root.get:" + args[0]);
                        return statusPath;
                    }
                    return null;
                });

        CriteriaQuery query = (CriteriaQuery) Proxy.newProxyInstance(
                CriteriaQuery.class.getClassLoader(),
                new Class<?>[] { CriteriaQuery.class },
                (proxy, method, args) -> "getResultType".equals(method.getName()) ? BookInstanceModel.class : proxy);

        CriteriaBuilder cb = (CriteriaBuilder) Proxy.newProxyInstance(
                CriteriaBuilder.class.getClassLoader(),
                new Class<?>[] { CriteriaBuilder.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "equal" -> {
                        events.add("cb.equal:" + args[0] + ":" + args[1]);
                        yield interfaceProxy(Predicate.class, "equal");
                    }
                    case "and" -> interfaceProxy(Predicate.class, "and");
                    default -> null;
                });

        Specification<BookInstanceModel> spec = BookInstanceSpecification.filterBorrowedOrReserved(
                "borrowed", null, null, null);
        Predicate result = spec.toPredicate(root, query, cb);

        assertEquals("and", result.toString());
        assertTrue(events.contains("root.get:status"));
        assertTrue(events.contains("cb.equal:statusPath:o"));
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Test
    void filterBorrowedOrReserved_reservedTabCountQuery_joinsReservationAndFiltersNonNull() {
        List<String> events = new ArrayList<>();
        Path resIdPath = interfaceProxy(Path.class, "resIdPath");

        Join resJoin = (Join) Proxy.newProxyInstance(
                Join.class.getClassLoader(),
                new Class<?>[] { Join.class },
                (proxy, method, args) -> {
                    if ("get".equals(method.getName()) && args != null && args.length == 1) {
                        events.add("resJoin.get:" + args[0]);
                        return resIdPath;
                    }
                    return null;
                });

        Root<BookInstanceModel> root = (Root<BookInstanceModel>) Proxy.newProxyInstance(
                Root.class.getClassLoader(),
                new Class<?>[] { Root.class },
                (proxy, method, args) -> {
                    if ("join".equals(method.getName()) && args != null && args.length == 2) {
                        events.add("root.join:" + args[0] + ":" + args[1]);
                        return resJoin;
                    }
                    return null;
                });

        CriteriaQuery query = (CriteriaQuery) Proxy.newProxyInstance(
                CriteriaQuery.class.getClassLoader(),
                new Class<?>[] { CriteriaQuery.class },
                (proxy, method, args) -> {
                    if ("getResultType".equals(method.getName())) {
                        return Long.class;
                    }
                    events.add("query." + method.getName());
                    return proxy;
                });

        CriteriaBuilder cb = (CriteriaBuilder) Proxy.newProxyInstance(
                CriteriaBuilder.class.getClassLoader(),
                new Class<?>[] { CriteriaBuilder.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "isNotNull" -> {
                        events.add("cb.isNotNull:" + args[0]);
                        yield interfaceProxy(Predicate.class, "isNotNull");
                    }
                    case "and" -> interfaceProxy(Predicate.class, "and");
                    default -> null;
                });

        Specification<BookInstanceModel> spec = BookInstanceSpecification.filterBorrowedOrReserved(
                "reserved", null, "status", "desc");
        Predicate result = spec.toPredicate(root, query, cb);

        assertEquals("and", result.toString());
        assertTrue(events.contains("root.join:reservation:" + JoinType.LEFT));
        assertTrue(events.contains("resJoin.get:id"));
        assertTrue(events.contains("cb.isNotNull:resIdPath"));
        assertTrue(events.stream().noneMatch(e -> e.startsWith("query.orderBy")));
    }

    @SuppressWarnings("unchecked")
    private static <T> T interfaceProxy(Class<T> iface, String label) {
        return (T) Proxy.newProxyInstance(
                iface.getClassLoader(),
                new Class<?>[] { iface },
                (proxy, method, args) -> "toString".equals(method.getName()) ? label : null);
    }
}
