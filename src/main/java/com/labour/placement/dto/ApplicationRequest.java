package com.labour.placement.dto;
import jakarta.validation.constraints.Size;
public record ApplicationRequest(@Size(max=500) String message) {}
