package com.salonease.report.controller;

import com.salonease.booking.entity.Booking;
import com.salonease.booking.entity.BookingServiceItem;
import com.salonease.booking.entity.BookingStatus;
import com.salonease.booking.entity.SalonSettings;
import com.salonease.booking.repository.BookingRepository;
import com.salonease.booking.repository.SalonSettingsRepository;
import com.salonease.common.ApiResponse;
import com.salonease.payment.entity.Payment;
import com.salonease.payment.entity.PaymentAttemptStatus;
import com.salonease.payment.entity.PaymentType;
import com.salonease.payment.repository.PaymentAttemptRepository;
import com.salonease.payment.repository.PaymentRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
public class AdminReportController {

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository attemptRepository;
    private final SalonSettingsRepository salonSettingsRepository;

    public AdminReportController(BookingRepository bookingRepository,
                                 PaymentRepository paymentRepository,
                                 PaymentAttemptRepository attemptRepository,
                                 SalonSettingsRepository salonSettingsRepository) {
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.attemptRepository = attemptRepository;
        this.salonSettingsRepository = salonSettingsRepository;
    }

    @GetMapping("/revenue")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Map<String, Object>>> revenueReport() {
        List<Payment> payments = paymentRepository.findAll();
        List<Booking> bookings = bookingRepository.findAll();

        BigDecimal advanceCollections = payments.stream()
                .filter(p -> p.getPaymentType() == PaymentType.ADVANCE)
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal balanceCollections = payments.stream()
                .filter(p -> p.getPaymentType() == PaymentType.BALANCE)
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalRevenue = advanceCollections.add(balanceCollections);

        BigDecimal outstandingBalances = bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.CONFIRMED
                        || b.getStatus() == BookingStatus.IN_PROGRESS
                        || b.getStatus() == BookingStatus.COMPLETED)
                .map(Booking::getBalanceDue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        ZoneId zone = ZoneId.of(salonSettingsRepository.findTopByOrderByIdAsc()
                .map(SalonSettings::getSalonTimezone).orElse("Asia/Kolkata"));
        Map<LocalDate, BigDecimal> dailyMap = new TreeMap<>();
        for (Payment p : payments) {
            LocalDate day = p.getReceivedAt().atZone(zone).toLocalDate();
            dailyMap.merge(day, p.getAmount(), BigDecimal::add);
        }
        List<Map<String, Object>> dailySeries = dailyMap.entrySet().stream()
                .map(e -> Map.<String, Object>of("date", e.getKey().toString(), "revenue", e.getValue()))
                .toList();

        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "totalRevenue", totalRevenue,
                "advanceCollections", advanceCollections,
                "balanceCollections", balanceCollections,
                "outstandingBalances", outstandingBalances,
                "dailySeries", dailySeries
        )));
    }

    @GetMapping("/bookings")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Map<String, Object>>> bookingSummaryReport() {
        List<Booking> bookings = bookingRepository.findAll();
        ZoneId zone = ZoneId.of(salonSettingsRepository.findTopByOrderByIdAsc()
                .map(SalonSettings::getSalonTimezone).orElse("Asia/Kolkata"));
        LocalDate today = LocalDate.now(zone);

        long todaysBookings = bookings.stream()
                .filter(b -> b.getAppointmentStart().atZone(zone).toLocalDate().equals(today))
                .count();
        long pendingVerifications = attemptRepository.findAllByStatusWithDetails(PaymentAttemptStatus.UNDER_REVIEW).size();

        Map<String, Long> byStatus = Arrays.stream(BookingStatus.values())
                .collect(Collectors.toMap(
                        Enum::name,
                        s -> bookings.stream().filter(b -> b.getStatus() == s).count(),
                        (a, b) -> a,
                        LinkedHashMap::new
                ));

        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "totalBookings", bookings.size(),
                "todaysBookings", todaysBookings,
                "pendingPaymentVerifications", pendingVerifications,
                "confirmedAppointments", byStatus.getOrDefault(BookingStatus.CONFIRMED.name(), 0L),
                "completedAppointments", byStatus.getOrDefault(BookingStatus.COMPLETED.name(), 0L),
                "byStatus", byStatus
        )));
    }

    @GetMapping("/services")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> popularServicesReport() {
        List<Booking> bookings = bookingRepository.findAllWithDetails();
        Map<String, Integer> counts = new HashMap<>();
        Map<String, BigDecimal> revenue = new HashMap<>();

        for (Booking b : bookings) {
            if (b.getStatus() == BookingStatus.EXPIRED || b.getStatus() == BookingStatus.CANCELLED) {
                continue;
            }
            for (BookingServiceItem item : b.getServices()) {
                String name = item.getServiceNameSnapshot();
                counts.merge(name, item.getQuantity(), Integer::sum);
                revenue.merge(name, item.getTotalPrice(), BigDecimal::add);
            }
        }

        List<Map<String, Object>> result = counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(e -> Map.<String, Object>of(
                        "serviceName", e.getKey(),
                        "bookingCount", e.getValue(),
                        "estimatedRevenue", revenue.getOrDefault(e.getKey(), BigDecimal.ZERO)
                ))
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @GetMapping("/staff")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> staffPerformanceReport() {
        List<Booking> bookings = bookingRepository.findAllWithDetails();
        Map<String, Long> totalByStaff = new HashMap<>();
        Map<String, Long> completedByStaff = new HashMap<>();
        Map<String, BigDecimal> collectedByStaff = new HashMap<>();

        for (Booking b : bookings) {
            if (b.getStatus() == BookingStatus.EXPIRED) {
                continue;
            }
            String name = b.getStylist().getDisplayName();
            totalByStaff.merge(name, 1L, Long::sum);
            if (b.getStatus() == BookingStatus.COMPLETED) {
                completedByStaff.merge(name, 1L, Long::sum);
            }
            collectedByStaff.merge(name, b.getAdvancePaid(), BigDecimal::add);
        }

        List<Map<String, Object>> result = totalByStaff.keySet().stream()
                .sorted()
                .map(name -> Map.<String, Object>of(
                        "stylistName", name,
                        "totalBookings", totalByStaff.getOrDefault(name, 0L),
                        "completedBookings", completedByStaff.getOrDefault(name, 0L),
                        "advanceCollected", collectedByStaff.getOrDefault(name, BigDecimal.ZERO)
                ))
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(result));
    }
}
