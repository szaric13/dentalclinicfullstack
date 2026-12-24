package com.dentalclinic.catalog;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/public/services")
@RequiredArgsConstructor
class ServiceController {

    private final ServiceCatalogService catalog;

    @GetMapping
    List<ServiceResponse> services() {
        return catalog.getAvailableServices().stream().map(ServiceResponse::from).toList();
    }
}
