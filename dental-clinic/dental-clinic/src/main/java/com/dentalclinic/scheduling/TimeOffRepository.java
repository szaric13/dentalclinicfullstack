package com.dentalclinic.scheduling;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

interface TimeOffRepository extends JpaRepository<TimeOff, Long> {

    /** Includes closures of the whole clinic. */
    @Query("select t from TimeOff t where (t.doctorId is null or t.doctorId = :doctorId) "
            + "and t.start < :to and t.end > :from")
    List<TimeOff> findAffectingDoctor(Long doctorId, LocalDateTime from, LocalDateTime to);

    @Query("select t from TimeOff t where (t.doctorId = :doctorId or (t.doctorId is null and :doctorId is null)) "
            + "and t.end > :after order by t.start")
    List<TimeOff> findUpcoming(Long doctorId, LocalDateTime after);
}
