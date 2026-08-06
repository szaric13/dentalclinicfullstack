# 🦷 Dental Clinic Management System

A full-stack web application developed to streamline dental clinic operations, including appointment scheduling, patient management, doctor workflows, and automated communication.

The system provides secure authentication, intelligent appointment scheduling, role-based access control, and notification services for patients, doctors, and administrators.

🌐 **Live Demo:** dentalclinicfullstack.onrender.com

---

# 🚀 Overview

Dental Clinic Management System is a production-oriented application designed to improve the workflow of a dental clinic by replacing manual scheduling and administration processes with a centralized digital platform.

The application supports multiple user roles:

- Patients
- Doctors
- Administrators

Each role has dedicated functionality and access permissions.

---

# ✨ Key Features

## 🔐 Authentication & Security

- JWT authentication with refresh tokens
- Role-based access control
- Separate authentication flows for patients and doctors
- SMS verification
- Email verification
- Password reset via email or SMS
- Secure password handling

---

# 📅 Appointment Management

The system provides an intelligent scheduling solution:

- Real-time appointment booking
- Automatic available slot calculation
- Working hours management
- Break time support
- Holiday scheduling
- Appointment rescheduling
- Appointment cancellation
- 24-hour cancellation policy
- Alternative appointment suggestions

---

# 👨‍⚕️ Doctor Portal

Doctors can manage their daily workflow:

- View and manage appointments
- Configure availability
- Manage patient interactions
- Receive patient reviews
- Track average ratings

---

# 🛠️ Administration

Administrators can manage:

- Doctors
- Dental services
- Clinic holidays
- Appointment statistics
- Revenue statistics dashboard

---

# 📩 Notifications

The system provides automated communication:

- Booking confirmations
- Appointment confirmations
- Cancellation notifications
- SMS delivery
- Email delivery

Implemented using:

- Twilio API
- JavaMailSender
- Thymeleaf email templates

---

# 🧪 Testing

The application includes automated testing for critical functionality.

Covered areas:

- Authentication flows
- Appointment booking logic
- Appointment cancellation
- Reviews
- Public API endpoints

Testing stack:

- JUnit 5
- MockMvc

Total:

- 30+ automated integration tests

---

# 🏗️ Architecture

The project follows a modern full-stack architecture:

```
React Frontend
       |
       |
REST API
       |
       |
Spring Boot Backend
       |
----------------------
|        |            |
MySQL   Services   External APIs
                 |
        ----------------
        |              |
      Twilio      Email Service
```

---

# 🛠️ Tech Stack

## Backend

- Java 21
- Spring Boot 4
- Spring Security
- JWT Authentication
- Refresh Tokens
- Spring Data JPA
- Hibernate
- MySQL
- Thymeleaf
- Twilio API
- JavaMailSender

---

## Frontend

- React 19
- Vite
- React Router
- Axios
- React Big Calendar
- Tailwind CSS

---

## Testing

- JUnit 5
- MockMvc
- Integration Testing

---

## DevOps & Deployment

- Docker
- Multi-stage Docker build
- GitHub Actions
- CI/CD Pipeline
- Render Cloud Deployment

---

# 🐳 Docker

The application is containerized using a multi-stage Docker build.

The process includes:

1. Building the React frontend
2. Building the Spring Boot backend
3. Creating an optimized production image
4. Running the application in a containerized environment

---

# ⚙️ CI/CD Pipeline

GitHub Actions automatically:

- Builds the application
- Runs automated tests
- Verifies changes before deployment

This ensures consistent and reliable delivery.

---

# 📚 Concepts Demonstrated

- Full-stack application development
- REST API design
- Authentication & authorization
- JWT security
- Role-based access control
- Database modeling
- ORM with Hibernate
- Automated testing
- Cloud deployment
- Containerization
- CI/CD practices

---

# 🔮 Future Improvements

- Swagger/OpenAPI documentation
- Redis caching
- Advanced admin dashboard
- End-to-end testing
- Improved monitoring and logging

---

# 👨‍💻 Author

**Strahinja Zarić**

Full Stack Developer  
Java • Spring Boot • React
