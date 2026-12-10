package ru.dryclean.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dryclean.dto.*;
import ru.dryclean.exception.BusinessException;
import ru.dryclean.exception.NotFoundException;
import ru.dryclean.model.*;
import ru.dryclean.repository.OrderRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Сервис заказов: онлайн-заявки, оформление приёмщиком, расчёт суммы,
 * смена статусов с историей, оплата, выдача, поиск с фильтрами.
 */
@Service
@Transactional
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    /** Допустимые поля сортировки таблицы заказов. */
    private static final Map<String, String> SORT_FIELDS = Map.of(
            "date", "createdAt", "total", "totalAmount", "status", "status",
            "number", "orderNumber", "ready", "readyDate");

    private final OrderRepository orders;
    private final CatalogService catalog;
    private final ReferenceService reference;
    private final UserService userService;
    private final OrderCalculator calculator;
    private final StatusTransitions transitions;

    public OrderService(OrderRepository orders, CatalogService catalog, ReferenceService reference,
                        UserService userService, OrderCalculator calculator, StatusTransitions transitions) {
        this.orders = orders;
        this.catalog = catalog;
        this.reference = reference;
        this.userService = userService;
        this.calculator = calculator;
        this.transitions = transitions;
    }

    // ---------- Клиент ----------

    /** Создаёт онлайн-заявку клиента со статусом REQUESTED. */
    public OrderDto createRequest(User client, OrderRequestForm form) {
        Order o = new Order();
        o.setClient(client);
        o.setBranch(reference.getBranch(form.branchId()));
        o.setStatus(OrderStatus.REQUESTED);
        o.setDropOffDate(form.dropOffDate());
        o.setComment(form.comment());
        for (OrderRequestForm.Item it : form.items()) {
            CleaningService s = activeService(it.serviceId());
            OrderItem item = new OrderItem();
            item.setService(s);
            item.setGarmentType(s.getName());
            item.setQuantity(it.quantity());
            item.setPrice(s.getPrice());
            o.addItem(item);
        }
        recalculate(o, form.dropOffDate());
        o.addHistory(new OrderStatusHistory(OrderStatus.REQUESTED, client, "Заявка с сайта"));
        return OrderDto.from(saveWithNumber(o));
    }

    /** Заказы клиента с фильтром по статусу и периоду. */
    @Transactional(readOnly = true)
    public List<OrderDto> clientOrders(Long clientId, OrderStatus status, LocalDate from, LocalDate to) {
        return orders.findByClientIdOrderByCreatedAtDesc(clientId).stream()
                .filter(o -> status == null || o.getStatus() == status)
                .filter(o -> from == null || !o.getCreatedAt().toLocalDate().isBefore(from))
                .filter(o -> to == null || !o.getCreatedAt().toLocalDate().isAfter(to))
                .map(OrderDto::from).toList();
    }

    /** Отмена заявки клиентом (только своей и только в статусе REQUESTED). */
    public OrderDto cancelByClient(User client, Long orderId) {
        Order o = get(orderId);
        if (!o.getClient().getId().equals(client.getId())) {
            throw new NotFoundException("Заказ не найден");
        }
        if (o.getStatus() != OrderStatus.REQUESTED) {
            throw new BusinessException("Отменить можно только заявку в статусе «Заявка»");
        }
        changeStatus(o, OrderStatus.CANCELLED, client, "Отменено клиентом");
        return OrderDto.from(o);
    }

    // ---------- Гость ----------

    /** Отслеживание заказа по номеру и телефону клиента. */
    @Transactional(readOnly = true)
    public TrackDto track(String number, String phone) {
        String normalized = phone == null ? "" : phone.replaceAll("[^0-9]", "");
        Order o = orders.findByOrderNumber(number == null ? "" : number.trim().toUpperCase())
                .filter(x -> x.getClient().getPhone().replaceAll("[^0-9]", "").equals(normalized))
                .orElseThrow(() -> new NotFoundException("Заказ с таким номером и телефоном не найден"));
        return new TrackDto(o.getOrderNumber(), o.getStatus(), o.getCreatedAt(), o.getReadyDate());
    }

    // ---------- Сотрудники ----------

    /** Поиск заказов по нескольким критериям с сортировкой и пагинацией. */
    @Transactional(readOnly = true)
    public PageDto<OrderDto> search(List<OrderStatus> statuses, Long branchId, LocalDate from, LocalDate to,
                                    Long clientId, String client, String number, LocalDate readyTo,
                                    String sort, int page, int size) {
        Specification<Order> spec = (root, query, cb) -> cb.conjunction();
        if (statuses != null && !statuses.isEmpty()) {
            spec = spec.and((root, query, cb) -> root.get("status").in(statuses));
        }
        if (branchId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("branch").get("id"), branchId));
        }
        if (from != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), from.atStartOfDay()));
        }
        if (to != null) {
            spec = spec.and((root, query, cb) -> cb.lessThan(root.get("createdAt"), to.plusDays(1).atStartOfDay()));
        }
        if (readyTo != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("readyDate"), readyTo));
        }
        if (clientId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("client").get("id"), clientId));
        }
        if (client != null && !client.isBlank()) {
            String like = "%" + client.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("client").get("fullName")), like),
                    cb.like(root.get("client").get("phone"), like)));
        }
        if (number != null && !number.isBlank()) {
            String like = "%" + number.trim().toUpperCase() + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.upper(root.get("orderNumber")), like));
        }
        var result = orders.findAll(spec, PageRequest.of(Math.max(page, 0), CatalogService.clampSize(size),
                parseSort(sort))).map(OrderDto::brief);
        return PageDto.of(result);
    }

    /** Полные данные заказа. */
    @Transactional(readOnly = true)
    public OrderDto find(Long id) {
        return OrderDto.from(get(id));
    }

    /** Создание заказа приёмщиком (вещи сданы — статус ACCEPTED). */
    public OrderDto create(User receptionist, OrderForm form) {
        Order o = new Order();
        o.setStatus(OrderStatus.ACCEPTED);
        o.setReceptionist(receptionist);
        o.setDropOffDate(LocalDate.now());
        applyForm(o, form);
        o.addHistory(new OrderStatusHistory(OrderStatus.ACCEPTED, receptionist, "Заказ оформлен в филиале"));
        log.info("Приёмщик {} оформил заказ", receptionist.getEmail());
        return OrderDto.from(saveWithNumber(o));
    }

    /** Редактирование заказа (только в статусах REQUESTED и ACCEPTED). */
    public OrderDto update(Long id, OrderForm form) {
        Order o = get(id);
        if (o.getStatus() != OrderStatus.REQUESTED && o.getStatus() != OrderStatus.ACCEPTED) {
            throw new BusinessException("Заказ можно изменять только до начала обработки");
        }
        applyForm(o, form);
        if (o.getPaidAmount().compareTo(o.getTotalAmount()) > 0) {
            throw new BusinessException("Новая сумма заказа меньше уже оплаченной");
        }
        return OrderDto.from(o);
    }

    /** Смена статуса сотрудником с проверкой допустимого перехода и прав роли. */
    public OrderDto changeStatus(User user, Long id, StatusChangeForm form) {
        Order o = get(id);
        if (form.status() == OrderStatus.DELIVERED) {
            return deliver(user, id);
        }
        if (!transitions.canRoleSet(user.getRole(), form.status())) {
            throw new BusinessException("Ваша роль не может установить статус " + form.status());
        }
        changeStatus(o, form.status(), user, form.comment());
        if (form.status() == OrderStatus.ACCEPTED && o.getReceptionist() == null) {
            o.setReceptionist(user);
            LocalDate start = LocalDate.now();
            o.setReadyDate(calculator.readyDate(start, o.getItems(), o.isUrgent()));
        }
        return OrderDto.from(o);
    }

    /** Внесение оплаты: сумма оплат не может превышать итог заказа. */
    public OrderDto pay(Long id, PaymentForm form) {
        Order o = get(id);
        if (o.getStatus() == OrderStatus.CANCELLED || o.getStatus() == OrderStatus.DELIVERED) {
            throw new BusinessException("По этому заказу нельзя принять оплату");
        }
        BigDecimal newPaid = o.getPaidAmount().add(form.amount());
        if (newPaid.compareTo(o.getTotalAmount()) > 0) {
            throw new BusinessException("Сумма оплаты превышает остаток к оплате ("
                    + o.getTotalAmount().subtract(o.getPaidAmount()) + " ₽)");
        }
        o.setPaidAmount(newPaid);
        log.info("По заказу {} внесена оплата {}", o.getOrderNumber(), form.amount());
        return OrderDto.from(o);
    }

    /** Выдача заказа клиенту: только из READY/DAMAGED и после полной оплаты. */
    public OrderDto deliver(User user, Long id) {
        Order o = get(id);
        if (!transitions.canRoleSet(user.getRole(), OrderStatus.DELIVERED)) {
            throw new BusinessException("Ваша роль не может выдавать заказы");
        }
        if (!transitions.isAllowed(o.getStatus(), OrderStatus.DELIVERED)) {
            throw new BusinessException("Выдать можно только готовый заказ");
        }
        if (o.getPaidAmount().compareTo(o.getTotalAmount()) < 0) {
            throw new BusinessException("Заказ оплачен не полностью — сначала примите оплату");
        }
        changeStatus(o, OrderStatus.DELIVERED, user, "Выдано клиенту");
        o.setDeliveredAt(LocalDateTime.now());
        return OrderDto.from(o);
    }

    // ---------- Вспомогательные методы ----------

    /** Проверяет переход, меняет статус и пишет запись в историю. */
    private void changeStatus(Order o, OrderStatus to, User by, String comment) {
        if (!transitions.isAllowed(o.getStatus(), to)) {
            throw new BusinessException("Недопустимый переход статуса: " + o.getStatus() + " → " + to);
        }
        o.setStatus(to);
        o.addHistory(new OrderStatusHistory(to, by, comment));
        log.info("Заказ {}: статус {} (пользователь {})", o.getOrderNumber(), to, by.getEmail());
    }

    /** Заполняет заказ данными формы приёмщика и пересчитывает сумму. */
    private void applyForm(Order o, OrderForm form) {
        User client = userService.get(form.clientId());
        if (client.getRole() != Role.CLIENT) {
            throw new BusinessException("Выбранный пользователь не является клиентом");
        }
        o.setClient(client);
        o.setBranch(reference.getBranch(form.branchId()));
        o.setUrgent(form.urgent());
        o.setDiscountPercent(form.discountPercent());
        o.setComment(form.comment());
        List<OrderItem> newItems = new ArrayList<>();
        for (OrderForm.Item it : form.items()) {
            CleaningService s = catalog.getService(it.serviceId());
            OrderItem item = new OrderItem();
            item.setService(s);
            item.setGarmentType(it.garmentType().trim());
            item.setFabric(reference.getFabricOrNull(it.fabricId()));
            item.setColour(it.colour());
            item.setDefects(it.defects());
            item.setQuantity(it.quantity());
            item.setPrice(s.getPrice());
            newItems.add(item);
        }
        o.getItems().clear();
        newItems.forEach(o::addItem);
        recalculate(o, o.getDropOffDate() != null ? o.getDropOffDate() : LocalDate.now());
    }

    /** Пересчитывает итоговую сумму и дату готовности. */
    private void recalculate(Order o, LocalDate start) {
        o.setTotalAmount(calculator.total(o.getItems(), o.isUrgent(), o.getDiscountPercent()));
        LocalDate base = start.isBefore(LocalDate.now()) ? LocalDate.now() : start;
        o.setReadyDate(calculator.readyDate(base, o.getItems(), o.isUrgent()));
    }

    /** Сохраняет новый заказ и присваивает номер вида DC-00016. */
    private Order saveWithNumber(Order o) {
        o.setOrderNumber("TMP-" + UUID.randomUUID());
        Order saved = orders.saveAndFlush(o);
        saved.setOrderNumber(String.format("DC-%05d", saved.getId()));
        return saved;
    }

    /** Возвращает активную услугу или ошибку. */
    private CleaningService activeService(Long id) {
        CleaningService s = catalog.getService(id);
        if (!s.isActive()) {
            throw new BusinessException("Услуга «" + s.getName() + "» сейчас недоступна");
        }
        return s;
    }

    /** Возвращает заказ по id. */
    private Order get(Long id) {
        return orders.findById(id).orElseThrow(() -> new NotFoundException("Заказ не найден"));
    }

    /** Разбирает параметр сортировки вида «total,desc». */
    private Sort parseSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by("createdAt").descending();
        }
        String[] parts = sort.split(",");
        String field = SORT_FIELDS.getOrDefault(parts[0], "createdAt");
        boolean desc = parts.length > 1 && parts[1].equalsIgnoreCase("desc");
        return desc ? Sort.by(field).descending() : Sort.by(field).ascending();
    }
}
