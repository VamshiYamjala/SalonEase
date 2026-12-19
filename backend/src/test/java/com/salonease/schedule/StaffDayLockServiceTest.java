package com.salonease.schedule;

import com.salonease.schedule.entity.StaffDayLock;
import com.salonease.schedule.repository.StaffDayLockRepository;
import com.salonease.schedule.service.StaffDayLockHelper;
import com.salonease.schedule.service.StaffDayLockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StaffDayLockServiceTest {

    @Mock
    private StaffDayLockRepository lockRepository;

    @Mock
    private StaffDayLockHelper lockHelper;

    private StaffDayLockService lockService;

    @BeforeEach
    void setUp() {
        lockService = new StaffDayLockService(lockRepository, lockHelper);
    }

    @Test
    void insertsLockRowBeforeAcquiringForUpdateToAvoidInnoDbGapLockDeadlock() {
        LocalDate dec22 = LocalDate.of(2026, 12, 22);
        StaffDayLock expected = new StaffDayLock();
        expected.setStaffId(2L);
        expected.setLockDate(dec22);

        when(lockRepository.existsByStaffIdAndLockDate(2L, dec22)).thenReturn(false);
        when(lockRepository.findForUpdate(2L, dec22)).thenReturn(Optional.of(expected));

        StaffDayLock actual = lockService.acquireDayLock(2L, dec22);

        assertThat(actual).isSameAs(expected);
        InOrder inOrder = inOrder(lockRepository, lockHelper);
        inOrder.verify(lockRepository).existsByStaffIdAndLockDate(2L, dec22);
        inOrder.verify(lockHelper).insertLockRow(2L, dec22);
        inOrder.verify(lockRepository).findForUpdate(2L, dec22);
    }

    @Test
    void recoversGracefullyWhenConcurrentThreadInsertsLockRowFirst() {
        LocalDate dec22 = LocalDate.of(2026, 12, 22);
        StaffDayLock expected = new StaffDayLock();
        expected.setStaffId(2L);
        expected.setLockDate(dec22);

        when(lockRepository.existsByStaffIdAndLockDate(2L, dec22)).thenReturn(false);
        doThrow(new DataIntegrityViolationException("Duplicate entry")).when(lockHelper).insertLockRow(2L, dec22);
        when(lockRepository.findForUpdate(2L, dec22)).thenReturn(Optional.of(expected));

        StaffDayLock actual = lockService.acquireDayLock(2L, dec22);

        assertThat(actual).isSameAs(expected);
        verify(lockRepository).findForUpdate(2L, dec22);
    }

    @Test
    void skipsInsertWhenLockRowAlreadyExists() {
        LocalDate dec22 = LocalDate.of(2026, 12, 22);
        StaffDayLock expected = new StaffDayLock();
        expected.setStaffId(2L);
        expected.setLockDate(dec22);

        when(lockRepository.existsByStaffIdAndLockDate(2L, dec22)).thenReturn(true);
        when(lockRepository.findForUpdate(2L, dec22)).thenReturn(Optional.of(expected));

        StaffDayLock actual = lockService.acquireDayLock(2L, dec22);

        assertThat(actual).isSameAs(expected);
        verify(lockHelper, never()).insertLockRow(anyLong(), any());
    }
}
