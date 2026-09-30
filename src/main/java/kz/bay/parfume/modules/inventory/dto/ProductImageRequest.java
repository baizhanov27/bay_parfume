package kz.bay.parfume.modules.inventory.dto;

import jakarta.validation.constraints.Size;

public record ProductImageRequest(@Size(max = 7200000) String imageDataUrl) { }
