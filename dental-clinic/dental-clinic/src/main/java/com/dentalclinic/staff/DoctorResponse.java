package com.dentalclinic.staff;

/** Professional details only; these are shown publicly on the clinic's site. */
record DoctorResponse(Long id, String firstName, String lastName, String email, String phone, String phoneOffice,
                      String specialization, String bio, String education, String expertise,
                      Integer yearsOfExperience, String workingHours, String instagram, String profileImage) {

    static DoctorResponse from(Doctor d) {
        return new DoctorResponse(d.getId(), d.getFirstName(), d.getLastName(), d.getEmail(), d.getPhone(),
                d.getPhoneOffice(), d.getSpecialization(), d.getBio(), d.getEducation(), d.getExpertise(),
                d.getYearsOfExperience(), d.getWorkingHours(), d.getInstagram(), d.getProfileImage());
    }
}
