package io.github.albertpec.greencharge.energy.client.dto;

import java.util.List;

public record GenerationResponse(List<GenerationDataEntry> data) {
}

