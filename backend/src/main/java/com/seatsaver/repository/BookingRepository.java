package com.seatsaver.repository;

import com.seatsaver.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByBookingDateAndStatusIn(LocalDate date, Collection<Booking.Status> statuses);

    List<Booking> findByBookingDateOrderByDeskDeskNumberAsc(LocalDate date);

    List<Booking> findByBookingDateBetween(LocalDate startDate, LocalDate endDate);

    List<Booking> findByUserIdOrderByBookingDateDescStartTimeDesc(Long userId);

    Optional<Booking> findFirstByDeskIdAndBookingDateAndStatusIn(
            Long deskId, LocalDate date, Collection<Booking.Status> statuses);

    Optional<Booking> findFirstByUserIdAndBookingDateAndStatusIn(
            Long userId, LocalDate date, Collection<Booking.Status> statuses);

    List<Booking> findByStatusAndBookingDateLessThanEqual(Booking.Status status, LocalDate date);

    long countByBookingDateAndDeskFloorIdAndStatusIn(
            LocalDate date, Long floorId, Collection<Booking.Status> statuses);

    long countByBookingDateAndStatusIn(LocalDate date, Collection<Booking.Status> statuses);
}
