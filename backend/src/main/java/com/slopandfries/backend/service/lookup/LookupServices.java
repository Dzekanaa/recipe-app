package com.slopandfries.backend.service.lookup;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

// Finds the right service by URL segment ("course-types" -> CourseTypeService).
@Component
public class LookupServices {

    private final Map<String, LookupService<?>> byPath;

    public LookupServices(List<LookupService<?>> services) {
        this.byPath = services.stream().collect(Collectors.toMap(LookupService::path, Function.identity()));
    }

    public LookupService<?> get(String path) {
        LookupService<?> service = byPath.get(path);
        if (service == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown lookup type: " + path);
        }
        return service;
    }
}
