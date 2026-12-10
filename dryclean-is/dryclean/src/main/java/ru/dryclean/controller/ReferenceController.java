package ru.dryclean.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.dryclean.dto.BranchDto;
import ru.dryclean.dto.FabricDto;
import ru.dryclean.dto.FaqDto;
import ru.dryclean.service.ReferenceService;

import java.util.List;

/**
 * REST-контроллер справочников: ткани, филиалы, FAQ.
 */
@RestController
@RequestMapping("/api")
public class ReferenceController {

    private final ReferenceService reference;

    public ReferenceController(ReferenceService reference) {
        this.reference = reference;
    }

    /** Справочник тканей. */
    @GetMapping("/fabrics")
    public List<FabricDto> fabrics() {
        return reference.fabrics();
    }

    /** Добавление ткани (мастер, админ). */
    @PostMapping("/fabrics")
    @PreAuthorize("hasAnyRole('TECHNICIAN','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public FabricDto createFabric(@Valid @RequestBody FabricDto dto) {
        return reference.saveFabric(null, dto);
    }

    /** Изменение ткани (мастер, админ). */
    @PutMapping("/fabrics/{id}")
    @PreAuthorize("hasAnyRole('TECHNICIAN','ADMIN')")
    public FabricDto updateFabric(@PathVariable Long id, @Valid @RequestBody FabricDto dto) {
        return reference.saveFabric(id, dto);
    }

    /** Удаление ткани (мастер, админ). */
    @DeleteMapping("/fabrics/{id}")
    @PreAuthorize("hasAnyRole('TECHNICIAN','ADMIN')")
    public ResponseEntity<Void> deleteFabric(@PathVariable Long id) {
        reference.deleteFabric(id);
        return ResponseEntity.noContent().build();
    }

    /** Список филиалов. */
    @GetMapping("/branches")
    public List<BranchDto> branches() {
        return reference.branches();
    }

    /** Добавление филиала. */
    @PostMapping("/branches")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public BranchDto createBranch(@Valid @RequestBody BranchDto dto) {
        return reference.saveBranch(null, dto);
    }

    /** Изменение филиала. */
    @PutMapping("/branches/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public BranchDto updateBranch(@PathVariable Long id, @Valid @RequestBody BranchDto dto) {
        return reference.saveBranch(id, dto);
    }

    /** Удаление филиала. */
    @DeleteMapping("/branches/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteBranch(@PathVariable Long id) {
        reference.deleteBranch(id);
        return ResponseEntity.noContent().build();
    }

    /** Список вопросов FAQ. */
    @GetMapping("/faq")
    public List<FaqDto> faq() {
        return reference.faq();
    }

    /** Добавление вопроса FAQ. */
    @PostMapping("/faq")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public FaqDto createFaq(@Valid @RequestBody FaqDto dto) {
        return reference.saveFaq(null, dto);
    }

    /** Изменение вопроса FAQ. */
    @PutMapping("/faq/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public FaqDto updateFaq(@PathVariable Long id, @Valid @RequestBody FaqDto dto) {
        return reference.saveFaq(id, dto);
    }

    /** Удаление вопроса FAQ. */
    @DeleteMapping("/faq/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteFaq(@PathVariable Long id) {
        reference.deleteFaq(id);
        return ResponseEntity.noContent().build();
    }
}
