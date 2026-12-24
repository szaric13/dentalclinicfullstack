package com.dentalclinic.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DentalServiceRepository extends JpaRepository<DentalService, Long> {
    /** In the order in which the clinic entered them. */
    List<DentalService> findByActiveTrueAndDeletedFalseOrderById();

    List<DentalService> findByDeletedFalseOrderById();
}
