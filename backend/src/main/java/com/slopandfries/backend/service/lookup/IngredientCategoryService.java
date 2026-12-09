package com.slopandfries.backend.service.lookup;

import com.slopandfries.backend.model.IngredientCategory;
import com.slopandfries.backend.repository.IngredientCategoryRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class IngredientCategoryService extends LookupService<IngredientCategory> {

    private final IngredientCategoryRepository repo;

    public IngredientCategoryService(IngredientCategoryRepository repo) {
        super(repo);
        this.repo = repo;
    }

    @Override
    public String path() {
        return "ingredient-categories";
    }

    @Override
    public String label() {
        return "Ingredient category";
    }

    @Override
    protected IngredientCategory newEntity(String name) {
        return new IngredientCategory(name);
    }

    @Override
    protected List<Usage> usages(Long id) {
        return List.of(
                new Usage(repo.countIngredientsUsing(id), "ingredient", "ingredients"),
                new Usage(repo.countRequestsProposing(id), "category request", "category requests"));
    }
}
