package com.salonease.servicecatalog.service;

import com.salonease.exception.ConflictException;
import com.salonease.exception.ResourceNotFoundException;
import com.salonease.servicecatalog.dto.CategoryRequest;
import com.salonease.servicecatalog.dto.CategoryResponse;
import com.salonease.servicecatalog.dto.ServiceRequest;
import com.salonease.servicecatalog.dto.ServiceResponse;
import com.salonease.servicecatalog.entity.SalonService;
import com.salonease.servicecatalog.entity.ServiceCategory;
import com.salonease.servicecatalog.repository.SalonServiceRepository;
import com.salonease.servicecatalog.repository.ServiceCategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class ServiceCatalogService {

    private final ServiceCategoryRepository categoryRepository;
    private final SalonServiceRepository serviceRepository;

    public ServiceCatalogService(ServiceCategoryRepository categoryRepository,
                                 SalonServiceRepository serviceRepository) {
        this.categoryRepository = categoryRepository;
        this.serviceRepository = serviceRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories(boolean includeInactive) {
        List<ServiceCategory> categories = includeInactive
                ? categoryRepository.findAllByOrderByDisplayOrderAscNameAsc()
                : categoryRepository.findAllByActiveTrueOrderByDisplayOrderAscNameAsc();
        return categories.stream().map(CategoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> listServices(boolean includeInactive,
                                              Long categoryId,
                                              boolean homeServiceOnly,
                                              String search) {
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        return serviceRepository.searchServices(!includeInactive, categoryId, homeServiceOnly, normalizedSearch)
                .stream()
                .map(ServiceResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ServiceResponse getPublicService(Long id) {
        SalonService service = serviceRepository.findByIdWithCategory(id)
                .filter(s -> s.isActive() && s.getCategory().isActive())
                .orElseThrow(() -> new ResourceNotFoundException("SERVICE_NOT_FOUND", "Service not found"));
        return ServiceResponse.from(service);
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String slug = toSlug(request.slug(), request.name());
        if (categoryRepository.findBySlugIgnoreCase(slug).isPresent()) {
            throw new ConflictException("CATEGORY_SLUG_EXISTS", "A category with this slug already exists");
        }
        ServiceCategory category = new ServiceCategory();
        category.setName(request.name().trim());
        category.setSlug(slug);
        category.setDescription(request.description() == null ? null : request.description().trim());
        category.setDisplayOrder(request.displayOrder() == null ? 0 : request.displayOrder());
        category.setActive(request.active() == null || request.active());
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        ServiceCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CATEGORY_NOT_FOUND", "Category not found"));
        String slug = toSlug(request.slug(), request.name());
        if (categoryRepository.existsBySlugIgnoreCaseAndIdNot(slug, id)) {
            throw new ConflictException("CATEGORY_SLUG_EXISTS", "A category with this slug already exists");
        }
        category.setName(request.name().trim());
        category.setSlug(slug);
        category.setDescription(request.description() == null ? null : request.description().trim());
        if (request.displayOrder() != null) {
            category.setDisplayOrder(request.displayOrder());
        }
        if (request.active() != null) {
            category.setActive(request.active());
        }
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public ServiceResponse createService(ServiceRequest request) {
        ServiceCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("CATEGORY_NOT_FOUND", "Category not found"));
        String slug = toSlug(request.slug(), request.name());
        if (serviceRepository.findBySlugIgnoreCase(slug).isPresent()) {
            throw new ConflictException("SERVICE_SLUG_EXISTS", "A service with this slug already exists");
        }

        SalonService service = new SalonService();
        applyServiceFields(service, category, slug, request);
        return ServiceResponse.from(serviceRepository.save(service));
    }

    @Transactional
    public ServiceResponse updateService(Long id, ServiceRequest request) {
        SalonService service = serviceRepository.findByIdWithCategory(id)
                .orElseThrow(() -> new ResourceNotFoundException("SERVICE_NOT_FOUND", "Service not found"));
        ServiceCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("CATEGORY_NOT_FOUND", "Category not found"));
        String slug = toSlug(request.slug(), request.name());
        if (serviceRepository.existsBySlugIgnoreCaseAndIdNot(slug, id)) {
            throw new ConflictException("SERVICE_SLUG_EXISTS", "A service with this slug already exists");
        }

        applyServiceFields(service, category, slug, request);
        return ServiceResponse.from(serviceRepository.save(service));
    }

    @Transactional
    public void deactivateService(Long id) {
        SalonService service = serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SERVICE_NOT_FOUND", "Service not found"));
        service.setActive(false);
        serviceRepository.save(service);
    }

    private void applyServiceFields(SalonService service,
                                    ServiceCategory category,
                                    String slug,
                                    ServiceRequest request) {
        service.setCategory(category);
        service.setName(request.name().trim());
        service.setSlug(slug);
        service.setDescription(request.description() == null ? null : request.description().trim());
        service.setPrice(request.price());
        service.setDurationMinutes(request.durationMinutes());
        service.setBufferMinutes(request.bufferMinutes() == null ? 0 : request.bufferMinutes());
        service.setImageUrl(request.imageUrl() == null || request.imageUrl().isBlank() ? null : request.imageUrl().trim());
        service.setHomeServiceAvailable(request.homeServiceAvailable() == null || request.homeServiceAvailable());
        service.setAdvancePercentageOverride(request.advancePercentageOverride());
        service.setActive(request.active() == null || request.active());
    }

    private static String toSlug(String requestedSlug, String name) {
        String raw = (requestedSlug != null && !requestedSlug.isBlank()) ? requestedSlug : name;
        String normalized = raw.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return normalized.isEmpty() ? "item-" + System.currentTimeMillis() : normalized;
    }
}
