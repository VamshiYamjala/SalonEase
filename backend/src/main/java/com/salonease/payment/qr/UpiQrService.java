package com.salonease.payment.qr;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

@Service
public class UpiQrService {

    private static final int QR_SIZE = 300;

    public String buildUpiUri(String merchantUpiId,
                              String merchantDisplayName,
                              BigDecimal amount,
                              String attemptReference,
                              String note) {
        String formattedAmount = amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
        return "upi://pay?pa=" + encode(merchantUpiId)
                + "&pn=" + encode(merchantDisplayName)
                + "&am=" + encode(formattedAmount)
                + "&cu=INR"
                + "&tr=" + encode(attemptReference)
                + "&tn=" + encode(note);
    }

    public byte[] generateQrPngBytes(String upiUri) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            Map<EncodeHintType, Object> hints = Map.of(
                    EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                    EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name(),
                    EncodeHintType.MARGIN, 1
            );
            BitMatrix matrix = writer.encode(upiUri, BarcodeFormat.QR_CODE, QR_SIZE, QR_SIZE, hints);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (WriterException | IOException ex) {
            throw new IllegalStateException("Failed to generate UPI QR code", ex);
        }
    }

    public String generateQrDataUrl(String upiUri) {
        byte[] bytes = generateQrPngBytes(upiUri);
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value.trim(), StandardCharsets.UTF_8)
                .replace("+", "%20");
    }
}
