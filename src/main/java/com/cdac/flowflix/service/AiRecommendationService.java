package com.cdac.flowflix.service;

import com.cdac.flowflix.dto.AiRecommendationRequest;
import com.cdac.flowflix.dto.AiRecommendationResponse;

public interface AiRecommendationService {

    AiRecommendationResponse recommend(AiRecommendationRequest request);
}
