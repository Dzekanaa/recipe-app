package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.Recipe;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecipeRepository extends JpaRepository<Recipe, Long> {

    Optional<Recipe> findByTitle(String title);

    boolean existsByTitle(String title);

    // number of published recipes of a user (calculated, not stored on the user)
    long countByAuthorId(Long authorId);

    List<Recipe> findAllByAuthorUsernameOrderByCreatedAtDesc(String username);
}
