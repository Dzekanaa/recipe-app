package com.slopandfries.backend.service.lookup;

import com.slopandfries.backend.model.MealType;
import com.slopandfries.backend.repository.MealTypeRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class MealTypeService extends LookupService<MealType> {

    private final MealTypeRepository repo;

    public MealTypeService(MealTypeRepository repo) {
        super(repo);
        this.repo = repo;
    }

    @Override
    public String path() {
        return "meal-types";
    }

    @Override
    public String label() {
        return "Meal type";
    }

    @Override
    protected MealType newEntity(String name) {
        return new MealType(name);
    }

    @Override
    protected List<Usage> usages(Long id) {
        return List.of(new Usage(repo.countRecipesUsing(id), "recipe", "recipes"));
    }
}
