package com.hospitalqueue.hospital_queue.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hospitalqueue.hospital_queue.domain.Appointment;
import com.hospitalqueue.hospital_queue.domain.Doctor;
import com.hospitalqueue.hospital_queue.exception.NotFoundException;
import com.hospitalqueue.hospital_queue.repository.AppointmentRepository;
import com.hospitalqueue.hospital_queue.repository.DoctorRepository;
import com.hospitalqueue.hospital_queue.web.CreateDoctorRequest;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;

    public DoctorService(DoctorRepository doctorRepository, AppointmentRepository appointmentRepository) {
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
    }

    public Doctor create(CreateDoctorRequest req) {
        if (!req.workEnd().isAfter(req.workStart())) {
            throw new IllegalArgumentException("workEnd must be after workStart");
        }
        return doctorRepository.save(new Doctor(
                req.name(), req.department(), req.workStart(), req.workEnd(), req.slotMinutes()));
    }

    public List<Doctor> findAll() {
        return doctorRepository.findAll();
    }

    public Doctor get(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Doctor " + id + " not found"));
    }

    // Free future slots of a doctor on one date
    @Transactional(readOnly = true)
    public List<LocalDateTime> availableSlots(Long doctorId, LocalDate date) {
        Doctor d = get(doctorId);

        Set<LocalDateTime> taken = appointmentRepository
                .findByDoctorIdAndActiveSlotBetween(doctorId, date.atStartOfDay(), date.atTime(23, 59, 59))
                .stream()
                .map(Appointment::getActiveSlot)
                .collect(Collectors.toSet());

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime end = date.atTime(d.getWorkEnd());
        List<LocalDateTime> free = new ArrayList<>();

        for (LocalDateTime slot = date.atTime(d.getWorkStart());
                !slot.plusMinutes(d.getSlotMinutes()).isAfter(end);
                slot = slot.plusMinutes(d.getSlotMinutes())) {
            if (slot.isAfter(now) && !taken.contains(slot)) {
                free.add(slot);
            }
        }
        return free;
    }
}