package ru.dryclean.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.dryclean.dto.CallbackDto;
import ru.dryclean.dto.CallbackForm;
import ru.dryclean.service.CallbackService;

import java.util.List;
import java.util.Map;

/**
 * REST-контроллер заявок на обратный звонок.
 */
@RestController
@RequestMapping("/api/callbacks")
public class CallbackController {

    private final CallbackService callbacks;

    public CallbackController(CallbackService callbacks) {
        this.callbacks = callbacks;
    }

    /** Новая заявка (доступно всем). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CallbackDto create(@Valid @RequestBody CallbackForm form) {
        return callbacks.create(form);
    }

    /** Список заявок (приёмщик, админ). */
    @GetMapping
    @PreAuthorize("hasAnyRole('RECEPTIONIST','ADMIN')")
    public List<CallbackDto> list() {
        return callbacks.list();
    }

    /** Отметка «обработано» (тело: {"handled": true}). */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECEPTIONIST','ADMIN')")
    public CallbackDto setHandled(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        return callbacks.setHandled(id, Boolean.TRUE.equals(body.get("handled")));
    }

    /** Удаление заявки. */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECEPTIONIST','ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        callbacks.delete(id);
        return ResponseEntity.noContent().build();
    }
}
