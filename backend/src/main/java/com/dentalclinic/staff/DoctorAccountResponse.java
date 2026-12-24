package com.dentalclinic.staff;

record DoctorAccountResponse(Long id, String firstName, String lastName, String email, String specialization,
                             String phone, boolean active, boolean admin) {

    static DoctorAccountResponse from(Doctor d) {
        return new DoctorAccountResponse(d.getId(), d.getFirstName(), d.getLastName(), d.getEmail(),
                d.getSpecialization(), d.getPhone(), d.isEnabled(), d.isAdmin());
    }
}
