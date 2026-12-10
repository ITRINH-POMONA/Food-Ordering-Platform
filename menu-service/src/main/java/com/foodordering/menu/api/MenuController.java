package com.foodordering.menu.api;

import com.foodordering.contracts.rest.MenuItemDto;
import com.foodordering.menu.domain.MenuItem;
import com.foodordering.menu.domain.MenuService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/menu")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping
    @Operation(summary = "List the menu, optionally filtered by category and/or name (FR-4)")
    public List<MenuItemDto> listMenu(@RequestParam(required = false) String category,
                                      @RequestParam(required = false) String name) {
        return menuService.listMenu(category, name).stream().map(MenuController::toDto).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one menu item (also used by the Order Service)")
    public MenuItemDto getItem(@PathVariable String id) {
        return toDto(menuService.getItem(id));
    }

    @PostMapping("/import")
    @Operation(summary = "Import meals from TheMealDB by search term or category (FR-1)")
    public ResponseEntity<?> importMeals(@RequestBody ImportRequest request) {
        if (request == null || !request.isValid()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Give a search term (query) or a category"));
        }
        int imported = menuService.importMeals(request.query(), request.category());
        return ResponseEntity.ok(new ImportResult(imported));
    }

    @PatchMapping("/{id}/availability")
    @Operation(summary = "Mark a menu item as available or unavailable (kitchen staff)")
    public MenuItemDto setAvailability(@PathVariable String id, @RequestBody AvailabilityRequest request) {
        return toDto(menuService.setAvailability(id, request.available()));
    }

    static MenuItemDto toDto(MenuItem item) {
        return new MenuItemDto(item.getId(), item.getName(), item.getCategory(), item.getArea(),
                item.getImageUrl(), item.getPrice(), item.isAvailable());
    }
}
