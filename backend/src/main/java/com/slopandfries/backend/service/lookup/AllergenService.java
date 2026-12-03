package com.slopandfries.backend.service.lookup;

import com.slopandfries.backend.model.Allergen;
import com.slopandfries.backend.repository.AllergenRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AllergenService extends LookupService<Allergen> {

    private final AllergenRepository repo;

    public AllergenService(AllergenRepository repo) {
        super(repo);
        this.repo = repo;
    }

    @Override
    public String path() {
        return "allergens";
    }

    @Override
    public String label() {
        return "Allergen";
    }

    @Override
    protected Allergen newEntity(String name) {
        return new Allergen(name);
    }

    @Override
    protected List<Usage> usages(Long id) {
        return List.of(
                new Usage(repo.countIngredientsUsing(id), "ingredient", "ingredients"),
                new Usage(repo.countUsersUsing(id), "user profile", "user profiles"));
    }
}
