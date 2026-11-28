package com.hospitalqueue.hospital_queue.web;

import jakarta.validation.constraints.NotNull;

public record EmergencyRequest(
        @NotNull Long doctorId,
        @NotNull Long patientId) {
}