package com.slopandfries.backend.service.lookup;

import com.slopandfries.backend.model.DietType;
import com.slopandfries.backend.repository.DietTypeRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DietTypeService extends LookupService<DietType> {

    private final DietTypeRepository repo;

    public DietTypeService(DietTypeRepository repo) {
        super(repo);
        this.repo = repo;
    }

    @Override
    public String path() {
        return "diet-types";
    }

    @Override
    public String label() {
        return "Diet type";
    }

    @Override
    protected DietType newEntity(String name) {
        return new DietType(name);
    }

    @Override
    protected List<Usage> usages(Long id) {
        return List.of(new Usage(repo.countRecipesUsing(id), "recipe", "recipes"));
    }
}
