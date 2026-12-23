package com.dentalclinic.staff;

import com.dentalclinic.shared.error.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NurseService {

    private final NurseRepository nurses;

    public List<Nurse> getActiveNurses() {
        return nurses.findByDeletedFalseAndActiveTrue();
    }

    public Nurse getActive(Long id) {
        return nurses.findById(id)
                .filter(n -> n.getActive() && !n.getDeleted())
                .orElseThrow(() -> BusinessException.notFound("NURSE_NOT_FOUND", "Sestra nije pronađena."));
    }
}
