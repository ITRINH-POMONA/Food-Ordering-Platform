package com.foodordering.menu.api;

import com.foodordering.menu.domain.MenuItem;
import com.foodordering.menu.domain.MenuItemNotFoundException;
import com.foodordering.menu.domain.MenuService;
import com.foodordering.menu.source.MealDbUnavailableException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MenuController.class)
class MenuControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MenuService menuService;

    @Test
    @Tag("FR-4")
    @DisplayName("FR-4: GET /api/menu passes the category and name filters and returns items with prices")
    void listWithFilters() throws Exception {
        MenuItem item = new MenuItem("1", "Chicken Handi", "Chicken", "Indian", "img");
        item.setPrice(new BigDecimal("13.00"));
        when(menuService.listMenu("Chicken", "handi")).thenReturn(List.of(item));

        mockMvc.perform(get("/api/menu").param("category", "Chicken").param("name", "handi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Chicken Handi"))
                .andExpect(jsonPath("$[0].price").value(13.00))
                .andExpect(jsonPath("$[0].available").value(true));
    }

    @Test
    @Tag("FR-1")
    @DisplayName("FR-1: POST /api/menu/import returns how many meals were imported")
    void importReturnsCount() throws Exception {
        when(menuService.importMeals("chicken", null)).thenReturn(3);

        mockMvc.perform(post("/api/menu/import").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"chicken\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(3));
    }

    @Test
    @Tag("FR-1")
    @Tag("NFR-11")
    @DisplayName("FR-1/NFR-11: an import without a search term or category is rejected with 400")
    void importNeedsQueryOrCategory() throws Exception {
        mockMvc.perform(post("/api/menu/import").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.reason").exists());
        verifyNoInteractions(menuService);
    }

    @Test
    @Tag("FR-5")
    @DisplayName("FR-5: an import that can not reach TheMealDB returns 503 with a clear message")
    void importOutageIs503() throws Exception {
        when(menuService.importMeals(any(), any())).thenThrow(new MealDbUnavailableException("down", null));

        mockMvc.perform(post("/api/menu/import").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"Beef\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.reason").value(org.hamcrest.Matchers.containsString("unavailable")));
    }

    @Test
    @DisplayName("GET /api/menu/{id} returns 404 for an unknown item")
    void unknownItemIs404() throws Exception {
        when(menuService.getItem("x")).thenThrow(new MenuItemNotFoundException("x"));

        mockMvc.perform(get("/api/menu/x")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PATCH /api/menu/{id}/availability updates the flag")
    void setAvailability() throws Exception {
        MenuItem item = new MenuItem("1", "Pie", "Pie", null, null);
        item.setPrice(new BigDecimal("12.00"));
        item.setAvailable(false);
        when(menuService.setAvailability(item.getId(), false)).thenReturn(item);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/menu/" + item.getId() + "/availability")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"available\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
        verify(menuService).setAvailability(item.getId(), false);
    }
}
