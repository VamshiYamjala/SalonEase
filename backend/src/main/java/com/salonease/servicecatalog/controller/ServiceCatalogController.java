package com.salonease.servicecatalog.controller;

import com.salonease.common.ApiResponse;
import com.salonease.servicecatalog.dto.CategoryResponse;
import com.salonease.servicecatalog.dto.ServiceResponse;
import com.salonease.servicecatalog.service.ServiceCatalogService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ServiceCatalogController {

    private final ServiceCatalogService catalogService;

    public ServiceCatalogController(ServiceCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/service-categories")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> listCategories() {
        return ResponseEntity.ok(ApiResponse.ok(catalogService.listCategories(false)));
    }

    @GetMapping("/services")
    public ResponseEntity<ApiResponse<List<ServiceResponse>>> listServices(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "false") boolean homeServiceOnly,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(ApiResponse.ok(
                catalogService.listServices(false, categoryId, homeServiceOnly, search)));
    }

    @GetMapping("/services/{id}")
    public ResponseEntity<ApiResponse<ServiceResponse>> getService(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(catalogService.getPublicService(id)));
    }
}
