package ru.dryclean.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dryclean.dto.CategoryDto;
import ru.dryclean.dto.PageDto;
import ru.dryclean.dto.ServiceDto;
import ru.dryclean.exception.ConflictException;
import ru.dryclean.exception.NotFoundException;
import ru.dryclean.model.Category;
import ru.dryclean.model.CleaningService;
import ru.dryclean.repository.CategoryRepository;
import ru.dryclean.repository.CleaningServiceRepository;
import ru.dryclean.repository.OrderItemRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Сервис каталога: категории и услуги с поиском, фильтрацией, сортировкой и пагинацией.
 */
@Service
@Transactional
public class CatalogService {

    /** Допустимые поля сортировки каталога (защита от произвольных полей). */
    private static final Map<String, String> SORT_FIELDS = Map.of(
            "name", "name", "price", "price", "turnaround", "turnaroundDays", "category", "category.name");

    private final CategoryRepository categories;
    private final CleaningServiceRepository services;
    private final OrderItemRepository orderItems;

    public CatalogService(CategoryRepository categories, CleaningServiceRepository services,
                          OrderItemRepository orderItems) {
        this.categories = categories;
        this.services = services;
        this.orderItems = orderItems;
    }

    // ---------- Категории ----------

    /** Список всех категорий по алфавиту. */
    @Transactional(readOnly = true)
    public List<CategoryDto> categories() {
        return categories.findAll(Sort.by("name")).stream().map(CategoryDto::from).toList();
    }

    /** Создаёт или обновляет категорию. */
    public CategoryDto saveCategory(Long id, CategoryDto dto) {
        Category c = id == null ? new Category() : categories.findById(id)
                .orElseThrow(() -> new NotFoundException("Категория не найдена"));
        if (!dto.name().trim().equalsIgnoreCase(c.getName()) && categories.existsByNameIgnoreCase(dto.name().trim())) {
            throw new ConflictException("Категория с таким названием уже существует");
        }
        c.setName(dto.name().trim());
        return CategoryDto.from(categories.save(c));
    }

    /** Удаляет категорию, если в ней нет услуг. */
    public void deleteCategory(Long id) {
        Category c = categories.findById(id).orElseThrow(() -> new NotFoundException("Категория не найдена"));
        if (services.existsByCategoryId(id)) {
            throw new ConflictException("В категории есть услуги — сначала удалите или перенесите их");
        }
        categories.delete(c);
    }

    // ---------- Услуги ----------

    /**
     * Поиск услуг с фильтрами по категории, названию и диапазону цены,
     * сортировкой и пагинацией. Неактивные услуги показываются только при includeInactive.
     */
    @Transactional(readOnly = true)
    public PageDto<ServiceDto> searchServices(Long categoryId, String q, BigDecimal minPrice, BigDecimal maxPrice,
                                              String sort, int page, int size, boolean includeInactive) {
        Specification<CleaningService> spec = (root, query, cb) -> cb.conjunction();
        if (!includeInactive) {
            spec = spec.and((root, query, cb) -> cb.isTrue(root.get("active")));
        }
        if (categoryId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId));
        }
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("name")), like));
        }
        if (minPrice != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("price"), minPrice));
        }
        if (maxPrice != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("price"), maxPrice));
        }
        Page<ServiceDto> result = services.findAll(spec, PageRequest.of(Math.max(page, 0),
                clampSize(size), parseSort(sort))).map(ServiceDto::from);
        return PageDto.of(result);
    }

    /** Возвращает услугу по id. */
    @Transactional(readOnly = true)
    public ServiceDto service(Long id) {
        return ServiceDto.from(getService(id));
    }

    /** Создаёт или обновляет услугу. */
    public ServiceDto saveService(Long id, ServiceDto dto) {
        CleaningService s = id == null ? new CleaningService() : getService(id);
        s.setCategory(categories.findById(dto.categoryId())
                .orElseThrow(() -> new NotFoundException("Категория не найдена")));
        s.setName(dto.name().trim());
        s.setDescription(dto.description());
        s.setPrice(dto.price());
        s.setTurnaroundDays(dto.turnaroundDays());
        s.setActive(dto.active());
        return ServiceDto.from(services.save(s));
    }

    /** Удаляет услугу, если она не используется в заказах. */
    public void deleteService(Long id) {
        CleaningService s = getService(id);
        if (orderItems.existsByServiceId(id)) {
            throw new ConflictException("Услуга используется в заказах — удалить нельзя. Сделайте её неактивной.");
        }
        services.delete(s);
    }

    /** Возвращает сущность услуги по id. */
    @Transactional(readOnly = true)
    public CleaningService getService(Long id) {
        return services.findById(id).orElseThrow(() -> new NotFoundException("Услуга не найдена"));
    }

    /** Разбирает параметр сортировки вида «price,desc». */
    private Sort parseSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by("category.name").and(Sort.by("name"));
        }
        String[] parts = sort.split(",");
        String field = SORT_FIELDS.getOrDefault(parts[0], "name");
        boolean desc = parts.length > 1 && parts[1].equalsIgnoreCase("desc");
        return desc ? Sort.by(field).descending() : Sort.by(field).ascending();
    }

    /** Ограничивает размер страницы допустимыми значениями. */
    static int clampSize(int size) {
        return size <= 0 ? 20 : Math.min(size, 200);
    }
}
