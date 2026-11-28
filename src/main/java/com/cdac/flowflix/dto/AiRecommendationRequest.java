package com.cdac.flowflix.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class AiRecommendationRequest {

    @NotBlank
    @Size(max = 500)
    private String preference;

    @Min(1)
    @Max(10)
    private int limit = 5;

    public String getPreference() {
        return preference;
    }

    public void setPreference(String preference) {
        this.preference = preference;
    }

    public int getLimit() {
        return limit;
    }

    public void setLimit(int limit) {
        this.limit = limit;
    }
}
