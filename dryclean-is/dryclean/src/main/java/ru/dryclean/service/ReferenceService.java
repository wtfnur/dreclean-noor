package ru.dryclean.service;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dryclean.dto.BranchDto;
import ru.dryclean.dto.FabricDto;
import ru.dryclean.dto.FaqDto;
import ru.dryclean.exception.ConflictException;
import ru.dryclean.exception.NotFoundException;
import ru.dryclean.model.Branch;
import ru.dryclean.model.Fabric;
import ru.dryclean.model.Faq;
import ru.dryclean.repository.BranchRepository;
import ru.dryclean.repository.FabricRepository;
import ru.dryclean.repository.FaqRepository;
import ru.dryclean.repository.OrderItemRepository;
import ru.dryclean.repository.OrderRepository;

import java.util.List;

/**
 * Сервис справочников: ткани, филиалы, FAQ.
 */
@Service
@Transactional
public class ReferenceService {

    private final FabricRepository fabrics;
    private final BranchRepository branches;
    private final FaqRepository faq;
    private final OrderItemRepository orderItems;
    private final OrderRepository orders;

    public ReferenceService(FabricRepository fabrics, BranchRepository branches, FaqRepository faq,
                            OrderItemRepository orderItems, OrderRepository orders) {
        this.fabrics = fabrics;
        this.branches = branches;
        this.faq = faq;
        this.orderItems = orderItems;
        this.orders = orders;
    }

    // ---------- Ткани ----------

    /** Список тканей по алфавиту. */
    @Transactional(readOnly = true)
    public List<FabricDto> fabrics() {
        return fabrics.findAll(Sort.by("name")).stream().map(FabricDto::from).toList();
    }

    /** Создаёт или обновляет ткань. */
    public FabricDto saveFabric(Long id, FabricDto dto) {
        Fabric f = id == null ? new Fabric() : fabrics.findById(id)
                .orElseThrow(() -> new NotFoundException("Ткань не найдена"));
        f.setName(dto.name().trim());
        f.setCareRecommendations(dto.careRecommendations());
        return FabricDto.from(fabrics.saveAndFlush(f));
    }

    /** Удаляет ткань, если она не указана в заказах. */
    public void deleteFabric(Long id) {
        Fabric f = fabrics.findById(id).orElseThrow(() -> new NotFoundException("Ткань не найдена"));
        if (orderItems.existsByFabricId(id)) {
            throw new ConflictException("Ткань указана в заказах — удалить нельзя");
        }
        fabrics.delete(f);
    }

    // ---------- Филиалы ----------

    /** Список филиалов. */
    @Transactional(readOnly = true)
    public List<BranchDto> branches() {
        return branches.findAll(Sort.by("id")).stream().map(BranchDto::from).toList();
    }

    /** Создаёт или обновляет филиал. */
    public BranchDto saveBranch(Long id, BranchDto dto) {
        Branch b = id == null ? new Branch() : getBranch(id);
        b.setAddress(dto.address().trim());
        b.setOpeningHours(dto.openingHours().trim());
        b.setPhone(dto.phone().trim());
        return BranchDto.from(branches.save(b));
    }

    /** Удаляет филиал, если в нём нет заказов. */
    public void deleteBranch(Long id) {
        Branch b = getBranch(id);
        if (orders.existsByBranchId(id)) {
            throw new ConflictException("В филиале есть заказы — удалить нельзя");
        }
        branches.delete(b);
    }

    /** Возвращает сущность филиала по id. */
    @Transactional(readOnly = true)
    public Branch getBranch(Long id) {
        return branches.findById(id).orElseThrow(() -> new NotFoundException("Филиал не найден"));
    }

    /** Возвращает ткань по id (или null, если id не задан). */
    @Transactional(readOnly = true)
    public Fabric getFabricOrNull(Long id) {
        return id == null ? null : fabrics.findById(id).orElseThrow(() -> new NotFoundException("Ткань не найдена"));
    }

    // ---------- FAQ ----------

    /** Список вопросов FAQ. */
    @Transactional(readOnly = true)
    public List<FaqDto> faq() {
        return faq.findAllByOrderBySortOrderAscIdAsc().stream().map(FaqDto::from).toList();
    }

    /** Создаёт или обновляет вопрос FAQ. */
    public FaqDto saveFaq(Long id, FaqDto dto) {
        Faq f = id == null ? new Faq() : faq.findById(id).orElseThrow(() -> new NotFoundException("Вопрос не найден"));
        f.setQuestion(dto.question().trim());
        f.setAnswer(dto.answer().trim());
        f.setSortOrder(dto.sortOrder());
        return FaqDto.from(faq.save(f));
    }

    /** Удаляет вопрос FAQ. */
    public void deleteFaq(Long id) {
        faq.delete(faq.findById(id).orElseThrow(() -> new NotFoundException("Вопрос не найден")));
    }
}
