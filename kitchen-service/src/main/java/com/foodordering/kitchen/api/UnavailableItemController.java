package com.foodordering.kitchen.api;

import com.foodordering.kitchen.domain.UnavailableItem;
import com.foodordering.kitchen.domain.UnavailableItemRepository;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Items the kitchen can not make right now; a paid order containing one is rejected (FR-21). */
@RestController
@RequestMapping("/api/kitchen/unavailable-items")
public class UnavailableItemController {

    private final UnavailableItemRepository repository;

    public UnavailableItemController(UnavailableItemRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    @Operation(summary = "List menu item ids the kitchen can not make")
    public List<String> list() {
        return repository.findAll().stream().map(UnavailableItem::getMenuItemId).toList();
    }

    @PutMapping("/{menuItemId}")
    @Operation(summary = "Mark a menu item as unavailable in the kitchen")
    public ResponseEntity<Void> markUnavailable(@PathVariable String menuItemId) {
        repository.save(new UnavailableItem(menuItemId));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{menuItemId}")
    @Operation(summary = "Mark a menu item as available again")
    public ResponseEntity<Void> markAvailable(@PathVariable String menuItemId) {
        repository.deleteById(menuItemId);
        return ResponseEntity.noContent().build();
    }
}
