package com.salonease.review.controller;

import com.salonease.booking.entity.Booking;
import com.salonease.booking.entity.BookingStatus;
import com.salonease.booking.repository.BookingRepository;
import com.salonease.common.ApiResponse;
import com.salonease.exception.BadRequestException;
import com.salonease.exception.ConflictException;
import com.salonease.exception.ForbiddenException;
import com.salonease.exception.ResourceNotFoundException;
import com.salonease.review.entity.Review;
import com.salonease.review.repository.ReviewRepository;
import com.salonease.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;

    public ReviewController(ReviewRepository reviewRepository, BookingRepository bookingRepository) {
        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
    }

    public record CreateReviewRequest(
            @NotNull Long bookingId,
            @Min(1) @Max(5) int rating,
            @Size(max = 2000) String comment
    ) {
    }

    public record ReviewResponse(
            Long id,
            Long bookingId,
            String bookingReference,
            String customerName,
            Long stylistId,
            String stylistName,
            int rating,
            String comment,
            Instant createdAt
    ) {
        static ReviewResponse from(Review r) {
            return new ReviewResponse(
                    r.getId(),
                    r.getBooking().getId(),
                    r.getBooking().getBookingReference(),
                    r.getCustomer().getFullName(),
                    r.getStylist().getId(),
                    r.getStylist().getDisplayName(),
                    r.getRating(),
                    r.getComment(),
                    r.getCreatedAt()
            );
        }
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<ReviewResponse>>> listReviews(
            @RequestParam(required = false) Long stylistId) {
        List<ReviewResponse> list = reviewRepository.findApprovedWithDetails(stylistId).stream()
                .map(ReviewResponse::from)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<ApiResponse<ReviewResponse>> createReview(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateReviewRequest request) {
        Booking booking = bookingRepository.findByIdWithDetails(request.bookingId())
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));

        if (!booking.getCustomer().getId().equals(principal.getId())) {
            throw new ForbiddenException("FORBIDDEN", "You can only review your own booking");
        }
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new BadRequestException("REVIEW_NOT_ALLOWED",
                    "Reviews can only be submitted after the appointment is completed");
        }
        if (reviewRepository.existsByBookingId(booking.getId())) {
            throw new ConflictException("REVIEW_ALREADY_SUBMITTED", "You have already reviewed this appointment");
        }

        Review review = new Review();
        review.setBooking(booking);
        review.setCustomer(booking.getCustomer());
        review.setStylist(booking.getStylist());
        review.setRating((byte) request.rating());
        review.setComment(request.comment() == null || request.comment().isBlank() ? null : request.comment().trim());
        review.setApproved(true);

        Review saved = reviewRepository.save(review);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Thank you for your review!", ReviewResponse.from(saved)));
    }
}
