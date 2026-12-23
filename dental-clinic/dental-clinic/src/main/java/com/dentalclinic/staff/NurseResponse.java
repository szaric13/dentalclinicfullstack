package com.dentalclinic.staff;

record NurseResponse(Long id, String firstName, String lastName, String role, String phone, String email, String bio,
                     String education, String expertise, Integer yearsOfExperience, String workingHours,
                     String profileImage) {

    static NurseResponse from(Nurse n) {
        return new NurseResponse(n.getId(), n.getFirstName(), n.getLastName(), n.getRole(), n.getPhone(),
                n.getEmail(), n.getBio(), n.getEducation(), n.getExpertise(), n.getYearsOfExperience(),
                n.getWorkingHours(), n.getProfileImage());
    }
}
