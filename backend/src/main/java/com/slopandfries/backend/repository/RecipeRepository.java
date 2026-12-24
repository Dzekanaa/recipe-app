package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.Recipe;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecipeRepository extends JpaRepository<Recipe, Long> {

    Optional<Recipe> findByTitle(String title);

    boolean existsByTitle(String title);

    // number of published recipes of a user (calculated, not stored on the user)
    long countByAuthorId(Long authorId);

    List<Recipe> findAllByAuthorUsernameOrderByCreatedAtDesc(String username);

    // the next four remove everything that still points to a recipe, before it is deleted
    @Modifying
    @Query(value = "delete from user_favorite_recipes where recipe_id = :id", nativeQuery = true)
    void removeFromFavorites(@Param("id") Long id);

    @Modifying
    @Query("update Recipe r set r.originalRecipe = null where r.originalRecipe.id = :id")
    void detachModifications(@Param("id") Long id);

    // replies point to their parent comment, so the links are cleared first
    @Modifying
    @Query("update RecipeComment c set c.parent = null where c.recipe.id = :id")
    void detachCommentReplies(@Param("id") Long id);

    @Modifying
    @Query("delete from RecipeComment c where c.recipe.id = :id")
    void deleteComments(@Param("id") Long id);
}
