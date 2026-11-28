package com.cdac.flowflix.controller;

import javax.validation.Valid;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cdac.flowflix.dto.AiRecommendationRequest;
import com.cdac.flowflix.dto.AiRecommendationResponse;
import com.cdac.flowflix.service.AiRecommendationService;

@RestController
@RequestMapping("/api/recommendation/ai")
@ConditionalOnProperty(name = "ai.recommendations.enabled", havingValue = "true")
public class AiRecommendationController {

    private final AiRecommendationService recommendationService;

    public AiRecommendationController(AiRecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @PostMapping
    public AiRecommendationResponse recommend(
            @Valid @RequestBody AiRecommendationRequest request) {
        return recommendationService.recommend(request);
    }
}
