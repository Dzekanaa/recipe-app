package com.slopandfries.backend.service.lookup;

import com.slopandfries.backend.dto.AdminLookupDto;
import com.slopandfries.backend.dto.LookupDto;
import com.slopandfries.backend.dto.PageResponse;
import com.slopandfries.backend.model.LookupEntity;
import com.slopandfries.backend.repository.LookupRepository;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// CRUD logic shared by all lookup types.
// A subclass only says what its URL is, how it is called and where it is used.
public abstract class LookupService<T extends LookupEntity> {

    public static final int MAX_PAGE_SIZE = 100;

    protected final LookupRepository<T> repository;

    protected LookupService(LookupRepository<T> repository) {
        this.repository = repository;
    }

    // URL segment, e.g. "course-types"
    public abstract String path();

    // name used in messages, e.g. "Course type"
    public abstract String label();

    protected abstract T newEntity(String name);

    // where a value is used, e.g. [3 recipes]; all counts 0 = not in use
    protected abstract List<Usage> usages(Long id);

    protected record Usage(long count, String singular, String plural) {
        String describe() {
            return count + " " + (count == 1 ? singular : plural);
        }
    }

    // ------------------------------------------------------------------ read

    @Transactional(readOnly = true)
    public List<LookupDto> findAll() {
        return repository.findAll(Sort.by(Sort.Order.asc("name").ignoreCase())).stream()
                .map(e -> new LookupDto(e.getId(), e.getName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminLookupDto> search(String search, int page, int size, String sort, String dir) {
        // only known columns can be sorted, anything else falls back to name
        String field = "id".equals(sort) ? "id" : "name";
        Sort.Order order = "desc".equalsIgnoreCase(dir) ? Sort.Order.desc(field) : Sort.Order.asc(field);
        if (field.equals("name")) {
            order = order.ignoreCase();
        }
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE), Sort.by(order));

        String term = search == null ? "" : search.trim();
        Page<T> result = term.isEmpty()
                ? repository.findAll(pageable)
                : repository.findByNameContainingIgnoreCase(term, pageable);
        return PageResponse.from(result.map(this::toAdminDto));
    }

    // ----------------------------------------------------------------- write

    @Transactional
    public AdminLookupDto create(String rawName) {
        String name = normalize(rawName);
        if (repository.existsByNameIgnoreCase(name)) {
            throw conflict(alreadyExists(name));
        }
        return toAdminDto(repository.save(newEntity(name)));
    }

    @Transactional
    public AdminLookupDto update(Long id, String rawName) {
        T entity = getOrThrow(id);
        String name = normalize(rawName);
        if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw conflict(alreadyExists(name));
        }
        entity.setName(name);
        return toAdminDto(entity);
    }

    @Transactional
    public void delete(Long id) {
        T entity = getOrThrow(id);
        String reason = inUseReason(entity.getName(), usages(id));
        if (reason != null) {
            throw conflict(reason);
        }
        repository.delete(entity);
        // flush now, so a database constraint error is reported from this request
        repository.flush();
    }

    // --------------------------------------------------------------- helpers

    private AdminLookupDto toAdminDto(T entity) {
        List<Usage> usages = usages(entity.getId());
        long total = usages.stream().mapToLong(Usage::count).sum();
        return new AdminLookupDto(entity.getId(), entity.getName(), total,
                usedBy(usages), inUseReason(entity.getName(), usages));
    }

    private T getOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                label() + " with id " + id + " does not exist. It may have been deleted already."));
    }

    // "3 recipes" / "2 ingredients and 1 user profile" / null
    private static String usedBy(List<Usage> usages) {
        List<String> parts = usages.stream().filter(u -> u.count() > 0).map(Usage::describe).toList();
        if (parts.isEmpty()) return null;
        if (parts.size() == 1) return parts.getFirst();
        return String.join(", ", parts.subList(0, parts.size() - 1)) + " and " + parts.getLast();
    }

    private String inUseReason(String name, List<Usage> usages) {
        String usedBy = usedBy(usages);
        if (usedBy == null) return null;
        return label() + " \"" + name + "\" cannot be deleted because it is used by " + usedBy
                + ". Remove it from those first, or rename it instead.";
    }

    private String alreadyExists(String name) {
        return label() + " \"" + name + "\" already exists.";
    }

    // trims and collapses repeated spaces: "  Main   course " -> "Main course"
    private static String normalize(String name) {
        return name == null ? "" : name.trim().replaceAll("\\s+", " ");
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
