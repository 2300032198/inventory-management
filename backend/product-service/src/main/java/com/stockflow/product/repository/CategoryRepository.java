package com.stockflow.product.repository;

import com.stockflow.product.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, String> {

    Optional<Category> findBySlugIgnoreCase(String slug);

    boolean existsBySlugIgnoreCase(String slug);

    boolean existsBySlugIgnoreCaseAndIdNot(String slug, String id);

    List<Category> findByActiveOrderByNameAsc(boolean active);

    List<Category> findAllByOrderByNameAsc();

    boolean existsByParentCategoryIdAndActiveTrue(String parentCategoryId);
}
