package ru.dryclean.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.dryclean.dto.CategoryDto;
import ru.dryclean.dto.PageDto;
import ru.dryclean.dto.ServiceDto;
import ru.dryclean.service.CatalogService;

import java.math.BigDecimal;
import java.util.List;

/**
 * REST-контроллер каталога: категории и услуги (чтение — всем, изменение — администратору).
 */
@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    /** Список категорий. */
    @GetMapping("/categories")
    public List<CategoryDto> categories() {
        return catalog.categories();
    }

    /** Создание категории. */
    @PostMapping("/categories")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryDto createCategory(@Valid @RequestBody CategoryDto dto) {
        return catalog.saveCategory(null, dto);
    }

    /** Изменение категории. */
    @PutMapping("/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoryDto updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryDto dto) {
        return catalog.saveCategory(id, dto);
    }

    /** Удаление категории. */
    @DeleteMapping("/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long id) {
        catalog.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Каталог услуг с фильтрами: категория, поиск по названию, диапазон цены,
     * сортировка (name|price|turnaround[,desc]) и пагинация.
     */
    @GetMapping("/services")
    public PageDto<ServiceDto> services(@RequestParam(required = false) Long category,
                                        @RequestParam(required = false) String q,
                                        @RequestParam(required = false) BigDecimal minPrice,
                                        @RequestParam(required = false) BigDecimal maxPrice,
                                        @RequestParam(required = false) String sort,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size,
                                        @RequestParam(defaultValue = "false") boolean all) {
        return catalog.searchServices(category, q, minPrice, maxPrice, sort, page, size, all);
    }

    /** Одна услуга. */
    @GetMapping("/services/{id}")
    public ServiceDto service(@PathVariable Long id) {
        return catalog.service(id);
    }

    /** Создание услуги. */
    @PostMapping("/services")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceDto createService(@Valid @RequestBody ServiceDto dto) {
        return catalog.saveService(null, dto);
    }

    /** Изменение услуги. */
    @PutMapping("/services/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ServiceDto updateService(@PathVariable Long id, @Valid @RequestBody ServiceDto dto) {
        return catalog.saveService(id, dto);
    }

    /** Удаление услуги. */
    @DeleteMapping("/services/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteService(@PathVariable Long id) {
        catalog.deleteService(id);
        return ResponseEntity.noContent().build();
    }
}
