package ru.dryclean.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dryclean.dto.CallbackDto;
import ru.dryclean.dto.CallbackForm;
import ru.dryclean.exception.NotFoundException;
import ru.dryclean.model.CallbackRequest;
import ru.dryclean.repository.CallbackRequestRepository;

import java.util.List;

/**
 * Сервис заявок на обратный звонок.
 */
@Service
@Transactional
public class CallbackService {

    private final CallbackRequestRepository callbacks;

    public CallbackService(CallbackRequestRepository callbacks) {
        this.callbacks = callbacks;
    }

    /** Сохраняет новую заявку от посетителя. */
    public CallbackDto create(CallbackForm form) {
        CallbackRequest c = new CallbackRequest();
        c.setName(form.name().trim());
        c.setPhone(form.phone().trim());
        c.setComment(form.comment());
        c.setConsent(form.consent());
        return CallbackDto.from(callbacks.save(c));
    }

    /** Все заявки (необработанные сначала). */
    @Transactional(readOnly = true)
    public List<CallbackDto> list() {
        return callbacks.findAllByOrderByHandledAscCreatedAtDesc().stream().map(CallbackDto::from).toList();
    }

    /** Отмечает заявку как обработанную (или снимает отметку). */
    public CallbackDto setHandled(Long id, boolean handled) {
        CallbackRequest c = callbacks.findById(id).orElseThrow(() -> new NotFoundException("Заявка не найдена"));
        c.setHandled(handled);
        return CallbackDto.from(c);
    }

    /** Удаляет заявку. */
    public void delete(Long id) {
        callbacks.delete(callbacks.findById(id).orElseThrow(() -> new NotFoundException("Заявка не найдена")));
    }
}
