package com.dentalclinic.notification;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class TwilioSmsSenderTest {

    @ParameterizedTest
    @CsvSource({"0641234567,+381641234567", "+381641234567,+381641234567", "00381641234567,+381641234567",
            "381641234567,+381641234567"})
    void numbersAreConvertedToInternationalFormat(String entered, String expected) {
        assertThat(TwilioSmsSender.toInternational(entered)).isEqualTo(expected);
    }
}
