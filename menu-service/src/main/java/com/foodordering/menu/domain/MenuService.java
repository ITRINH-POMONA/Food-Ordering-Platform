package com.foodordering.menu.domain;

import com.foodordering.menu.pricing.PriceRule;
import com.foodordering.menu.source.MenuSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MenuService {

    private static final Logger log = LoggerFactory.getLogger(MenuService.class);

    private final MenuItemRepository repository;
    private final MenuSource source;
    private final PriceRule priceRule;

    public MenuService(MenuItemRepository repository, MenuSource source, PriceRule priceRule) {
        this.repository = repository;
        this.source = source;
        this.priceRule = priceRule;
    }

    /** FR-4: list the menu, optionally filtered by category and/or a name fragment. */
    @Transactional(readOnly = true)
    public List<MenuItem> listMenu(String category, String name) {
        boolean hasCategory = hasText(category);
        boolean hasName = hasText(name);
        if (hasCategory && hasName) {
            return repository.findByCategoryIgnoreCaseAndNameContainingIgnoreCaseOrderByName(
                    category.trim(), name.trim());
        }
        if (hasCategory) {
            return repository.findByCategoryIgnoreCaseOrderByName(category.trim());
        }
        if (hasName) {
            return repository.findByNameContainingIgnoreCaseOrderByName(name.trim());
        }
        return repository.findAllByOrderByName();
    }

    @Transactional(readOnly = true)
    public MenuItem getItem(String id) {
        return repository.findById(id).orElseThrow(() -> new MenuItemNotFoundException(id));
    }

    /**
     * FR-1, FR-3: imports meals by search term or by category, prices them and saves them.
     * An item imported before is updated in place (matched by its TheMealDB id), so its
     * menu id and availability stay the same. If TheMealDB is down this throws
     * MealDbUnavailableException and nothing stored changes (FR-5).
     *
     * @return the number of items imported or updated
     */
    @Transactional
    public int importMeals(String query, String category) {
        List<MenuItem> fetched = hasText(category)
                ? source.byCategory(category.trim())
                : source.search(query.trim());
        for (MenuItem item : fetched) {
            MenuItem stored = repository.findByMealDbId(item.getMealDbId())
                    .map(existing -> {
                        existing.updateFrom(item);
                        return existing;
                    })
                    .orElse(item);
            stored.setPrice(priceRule.priceFor(stored.getCategory()));
            repository.save(stored);
        }
        log.info("Imported {} meals (query={}, category={})", fetched.size(), query, category);
        return fetched.size();
    }

    /** Kitchen staff can mark an item as (un)available; ordering checks this flag (FR-7). */
    @Transactional
    public MenuItem setAvailability(String id, boolean available) {
        MenuItem item = getItem(id);
        item.setAvailable(available);
        return repository.save(item);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
