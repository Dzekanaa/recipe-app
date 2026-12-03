package com.slopandfries.backend.service.lookup;

import com.slopandfries.backend.model.CourseType;
import com.slopandfries.backend.repository.CourseTypeRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CourseTypeService extends LookupService<CourseType> {

    private final CourseTypeRepository repo;

    public CourseTypeService(CourseTypeRepository repo) {
        super(repo);
        this.repo = repo;
    }

    @Override
    public String path() {
        return "course-types";
    }

    @Override
    public String label() {
        return "Course type";
    }

    @Override
    protected CourseType newEntity(String name) {
        return new CourseType(name);
    }

    @Override
    protected List<Usage> usages(Long id) {
        return List.of(new Usage(repo.countRecipesUsing(id), "recipe", "recipes"));
    }
}
