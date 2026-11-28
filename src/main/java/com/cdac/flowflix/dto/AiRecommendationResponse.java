package com.cdac.flowflix.dto;

import java.util.List;

public class AiRecommendationResponse {

    private final String preference;
    private final List<RecommendationDTO> recommendations;

    public AiRecommendationResponse(
            String preference,
            List<RecommendationDTO> recommendations) {
        this.preference = preference;
        this.recommendations = recommendations;
    }

    public String getPreference() {
        return preference;
    }

    public List<RecommendationDTO> getRecommendations() {
        return recommendations;
    }
}
