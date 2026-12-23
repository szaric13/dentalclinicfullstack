package com.dentalclinic;

import com.dentalclinic.catalog.DentalService;
import com.dentalclinic.catalog.DentalServiceRepository;
import com.dentalclinic.identity.DoctorLoginRequest;
import com.dentalclinic.identity.PasswordResetToken;
import com.dentalclinic.identity.PasswordResetTokenRepository;
import com.dentalclinic.identity.PatientLoginRequest;
import com.dentalclinic.identity.PatientRegisterRequest;
import com.dentalclinic.identity.PatientVerifyRequest;
import com.dentalclinic.identity.RefreshTokenRepository;
import com.dentalclinic.patient.Patient;
import com.dentalclinic.patient.PatientRepository;
import com.dentalclinic.staff.Doctor;
import com.dentalclinic.staff.DoctorRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.dentalclinic.shared.security.AuthenticatedUser;
import com.dentalclinic.shared.security.Role;
import com.dentalclinic.support.MySqlTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Import(MySqlTestConfiguration.class)
@Transactional
class DentalClinicApplicationTests {

	@Autowired
	private WebApplicationContext context;

	/** No test may contact a real mail server. */
	@MockitoBean
	private JavaMailSender mailSender;

	private MockMvc mockMvc;
	private ObjectMapper objectMapper;

	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private PatientRepository patientRepository;
	@Autowired private DoctorRepository doctorRepository;
	@Autowired private RefreshTokenRepository refreshTokenRepository;
	@Autowired private PasswordResetTokenRepository passwordResetTokenRepository;
	@Autowired private DentalServiceRepository dentalServiceRepository;

	@BeforeEach
	void setUp() {
		objectMapper = new ObjectMapper();
		objectMapper.registerModule(new JavaTimeModule());
		objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
		mockMvc = MockMvcBuilders.webAppContextSetup(context)
				.addFilters()
				.build();

		refreshTokenRepository.deleteAll();
		passwordResetTokenRepository.deleteAll();
		patientRepository.deleteAll();
		doctorRepository.deleteAll();
		dentalServiceRepository.deleteAll();
	}

	private void setSecurityContext(Long userId, String role) {
		UsernamePasswordAuthenticationToken auth =
				new UsernamePasswordAuthenticationToken(new AuthenticatedUser(userId, Role.valueOf(role)), null,
						List.of(new SimpleGrantedAuthority("ROLE_" + role)));
		SecurityContextHolder.getContext().setAuthentication(auth);
	}

	private void clearSecurityContext() {
		SecurityContextHolder.clearContext();
	}


	@Test
	void testRegisterPatient() throws Exception {
		PatientRegisterRequest req = buildRegisterRequest("0601234567", "lozinka123", "Marko", "Marković",
				"marko@example.com", LocalDate.of(1990, 5, 15), "Beleška");

		mockMvc.perform(post("/api/auth/patient/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(req)))
				.andExpect(status().isOk());
	}

	@Test
	void testRegisterDuplicatePhone() throws Exception {
		savePatient("0601234567", "lozinka123", true, true);
		PatientRegisterRequest req = buildRegisterRequest("0601234567", "lozinka123", "Marko", "Marković",
				"marko2@example.com", null, null);

		mockMvc.perform(post("/api/auth/patient/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(req)))
				.andExpect(status().isBadRequest());
	}

	@Test
	void testVerifyPatient() throws Exception {
		Patient p = Patient.builder().phone("0635556666").password("x").firstName("Ana").lastName("Anić")
				.email("ana@example.com").phoneVerificationCode("123456")
				.phoneVerificationCodeExpiry(LocalDateTime.now().plusMinutes(5))
				.phoneVerified(false).active(false).deleted(false).build();
		patientRepository.save(p);

		PatientVerifyRequest req = new PatientVerifyRequest();
		req.setPhone("0635556666");
		req.setCode("123456");

		mockMvc.perform(post("/api/auth/patient/verify-phone")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(req)))
				.andExpect(status().isOk());
	}

	@Test
	void testLoginPatient() throws Exception {
		savePatient("0619876543", "mojasifra", true, true);

		PatientLoginRequest req = new PatientLoginRequest();
		req.setPhone("0619876543");
		req.setPassword("mojasifra");

		mockMvc.perform(post("/api/auth/patient/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(req)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.refreshToken").isNotEmpty());
	}

	@Test
	void testLoginDoctor() throws Exception {
		Doctor doctor = Doctor.builder().firstName("Dušica").lastName("Kotarac")
				.email("dusica@test.com").password(passwordEncoder.encode("doktor123"))
				.specialization("Ortodoncija").active(true).deleted(false).build();
		doctorRepository.save(doctor);

		DoctorLoginRequest req = new DoctorLoginRequest();
		req.setEmail("dusica@test.com");
		req.setPassword("doktor123");

		mockMvc.perform(post("/api/auth/doctor/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(req)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty());
	}

	@Test
	void testResendVerification() throws Exception {
		Patient p = Patient.builder().phone("0601111111").password("x").firstName("x").lastName("x")
				.email("x@x.com").phoneVerified(false).active(false).deleted(false).build();
		patientRepository.save(p);

		mockMvc.perform(post("/api/auth/patient/resend-verification")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"phone\":\"0601111111\"}"))
				.andExpect(status().isOk());
	}

	@Test
	void testForgotPasswordEmail() throws Exception {
		Patient p = savePatient("0612222222", "x", true, true);
		p.setEmail("test@test.com");
		patientRepository.save(p);

		mockMvc.perform(post("/api/auth/patient/forgot-password")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"test@test.com\"}"))
				.andExpect(status().isOk());
	}

	@Test
	void testResetPassword() throws Exception {
		Patient p = savePatient("0613333333", "x", true, true);
		PasswordResetToken token = PasswordResetToken.builder()
				.patient(p).token("abc123").expiryDate(LocalDateTime.now().plusHours(1)).used(false).build();
		passwordResetTokenRepository.save(token);

		mockMvc.perform(post("/api/auth/patient/reset-password")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"abc123\",\"newPassword\":\"nova123\"}"))
				.andExpect(status().isOk());
	}

	@Test
	void testForgotPasswordPhone() throws Exception {
		savePatient("0614444444", "x", true, true);

		mockMvc.perform(post("/api/auth/patient/forgot-password-phone")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"phone\":\"0614444444\"}"))
				.andExpect(status().isOk());
	}

	@Test
	void testResetPasswordPhone() throws Exception {
		Patient p = savePatient("0615555555", "x", true, true);
		p.setPhoneVerificationCode("654321");
		p.setPhoneVerificationCodeExpiry(LocalDateTime.now().plusMinutes(5));
		patientRepository.save(p);

		mockMvc.perform(post("/api/auth/patient/reset-password-phone")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"phone\":\"0615555555\",\"code\":\"654321\",\"newPassword\":\"nova123\"}"))
				.andExpect(status().isOk());
	}

	@Test
	void testLogout() throws Exception {
		mockMvc.perform(post("/api/auth/logout")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"nepostojeći\"}"))
				.andExpect(status().isBadRequest());
	}


	@Test
	void testGetPatientProfile() throws Exception {
		Patient p = savePatient("0616666666", "lozinka", true, true);
		setSecurityContext(p.getId(), "PATIENT");

		mockMvc.perform(get("/api/patient/profile"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.phone").value("0616666666"));

		clearSecurityContext();
	}


	@Test
	void testGetDoctorProfile() throws Exception {
		Doctor d = saveDoctor("dr3@test.com", "doktor123", "Hirurgija");
		setSecurityContext(d.getId(), "DOCTOR");

		mockMvc.perform(get("/api/doctor/profile"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("dr3@test.com"));

		clearSecurityContext();
	}




	@Test
	void testGetPublicDoctors() throws Exception {
		saveDoctor("public@test.com", "x", "Opšta");

		mockMvc.perform(get("/api/public/doctors"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)));
	}

	@Test
	void testGetPublicServices() throws Exception {
		saveService("Usluga1", 30, "Opšta");

		mockMvc.perform(get("/api/public/services"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)));
	}



	private Patient savePatient(String phone, String password, boolean active, boolean verified) {
		Patient p = Patient.builder()
				.phone(phone).password(passwordEncoder.encode(password))
				.firstName("Ime").lastName("Prezime")
				.email(phone + "@test.com")
				.active(active).phoneVerified(verified).deleted(false).build();
		return patientRepository.save(p);
	}

	private PatientRegisterRequest buildRegisterRequest(String phone, String pass, String fn, String ln,
														String email, LocalDate dob, String notes) {
		PatientRegisterRequest r = new PatientRegisterRequest();
		r.setPhone(phone);
		r.setPassword(pass);
		r.setFirstName(fn);
		r.setLastName(ln);
		r.setEmail(email);
		r.setDateOfBirth(dob);
		r.setNotes(notes);
		return r;
	}

	private Doctor saveDoctor(String email, String password, String specialization) {
		Doctor d = Doctor.builder()
				.firstName("Dr").lastName("Test")
				.email(email).password(passwordEncoder.encode(password))
				.specialization(specialization).active(true).deleted(false).build();
		return doctorRepository.save(d);
	}

	private DentalService saveService(String name, int duration, String specialization) {
		DentalService s = DentalService.builder()
				.name(name).durationMinutes(duration).specialization(specialization)
				.active(true).deleted(false).build();
		return dentalServiceRepository.save(s);
	}

}