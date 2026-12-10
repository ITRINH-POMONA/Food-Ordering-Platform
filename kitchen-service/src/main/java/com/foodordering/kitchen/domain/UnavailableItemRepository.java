package com.foodordering.kitchen.domain;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UnavailableItemRepository extends JpaRepository<UnavailableItem, String> {
}
