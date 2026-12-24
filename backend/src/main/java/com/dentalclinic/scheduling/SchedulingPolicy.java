package com.dentalclinic.scheduling;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;
import java.time.LocalTime;

/**
 * @param patientNotice how long before the start a patient may still cancel or move an appointment
 * @param doctorNotice  the same for doctors; zero by default, because a doctor who falls ill must be able to cancel
 * @param reminderTime  from when on, on the day before an appointment, its patient is reminded
 */
@ConfigurationProperties("clinic.scheduling")
record SchedulingPolicy(@DefaultValue("24h") Duration patientNotice,
                        @DefaultValue("0h") Duration doctorNotice,
                        @DefaultValue("10:00") LocalTime reminderTime) {
}
