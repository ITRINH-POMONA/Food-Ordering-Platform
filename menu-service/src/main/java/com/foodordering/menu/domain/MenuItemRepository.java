package com.foodordering.menu.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MenuItemRepository extends JpaRepository<MenuItem, String> {

    Optional<MenuItem> findByMealDbId(String mealDbId);

    List<MenuItem> findByCategoryIgnoreCaseOrderByName(String category);

    List<MenuItem> findByNameContainingIgnoreCaseOrderByName(String name);

    List<MenuItem> findByCategoryIgnoreCaseAndNameContainingIgnoreCaseOrderByName(String category, String name);

    List<MenuItem> findAllByOrderByName();
}
