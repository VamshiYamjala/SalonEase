package com.salonease.servicecatalog.controller;

import com.salonease.common.ApiResponse;
import com.salonease.servicecatalog.dto.CategoryRequest;
import com.salonease.servicecatalog.dto.CategoryResponse;
import com.salonease.servicecatalog.dto.ServiceRequest;
import com.salonease.servicecatalog.dto.ServiceResponse;
import com.salonease.servicecatalog.service.ServiceCatalogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminServiceCatalogController {

    private final ServiceCatalogService catalogService;

    public AdminServiceCatalogController(ServiceCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/service-categories")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> listAllCategories() {
        return ResponseEntity.ok(ApiResponse.ok(catalogService.listCategories(true)));
    }

    @PostMapping("/service-categories")
    public ResponseEntity<ApiResponse<CategoryResponse>> createCategory(
            @Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Category created", catalogService.createCategory(request)));
    }

    @PutMapping("/service-categories/{id}")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Category updated", catalogService.updateCategory(id, request)));
    }

    @GetMapping("/services")
    public ResponseEntity<ApiResponse<List<ServiceResponse>>> listAllServices(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(ApiResponse.ok(
                catalogService.listServices(true, categoryId, false, search)));
    }

    @PostMapping("/services")
    public ResponseEntity<ApiResponse<ServiceResponse>> createService(
            @Valid @RequestBody ServiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Service created", catalogService.createService(request)));
    }

    @PutMapping("/services/{id}")
    public ResponseEntity<ApiResponse<ServiceResponse>> updateService(
            @PathVariable Long id,
            @Valid @RequestBody ServiceRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Service updated", catalogService.updateService(id, request)));
    }

    @DeleteMapping("/services/{id}")
    public ResponseEntity<ApiResponse<Void>> deactivateService(@PathVariable Long id) {
        catalogService.deactivateService(id);
        return ResponseEntity.ok(ApiResponse.ok("Service deactivated", null));
    }
}
