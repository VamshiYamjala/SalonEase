package com.salonease.payment;

import com.salonease.payment.qr.UpiQrService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class UpiQrServiceTest {

    @Test
    void buildsCompliantUpiUriAndPngQrDataUrl() {
        UpiQrService service = new UpiQrService();
        String uri = service.buildUpiUri(
                "salon@okaxis",
                "SalonEase Studio",
                new BigDecimal("230.00"),
                "SE-20261217-000123-P1",
                "SalonEase Advance SE-20261217-000123"
        );

        assertThat(uri).startsWith("upi://pay?");
        assertThat(uri).contains("pa=salon%40okaxis");
        assertThat(uri).contains("am=230.00");
        assertThat(uri).contains("cu=INR");
        assertThat(uri).contains("tr=SE-20261217-000123-P1");

        String dataUrl = service.generateQrDataUrl(uri);
        assertThat(dataUrl).startsWith("data:image/png;base64,");
        assertThat(dataUrl.length()).isGreaterThan(100);
    }
}
