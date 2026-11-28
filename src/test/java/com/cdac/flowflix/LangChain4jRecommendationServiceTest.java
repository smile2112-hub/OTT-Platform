package com.cdac.flowflix;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.cdac.flowflix.dto.AiRecommendationRequest;
import com.cdac.flowflix.dto.AiRecommendationResponse;
import com.cdac.flowflix.model.Movie;
import com.cdac.flowflix.repository.RecommendationRepository;
import com.cdac.flowflix.serviceImpl.LangChain4jRecommendationService;

import dev.langchain4j.model.chat.ChatLanguageModel;

@ExtendWith(MockitoExtension.class)
class LangChain4jRecommendationServiceTest {

    @Mock
    private ChatLanguageModel chatModel;

    @Mock
    private RecommendationRepository recommendationRepository;

    @InjectMocks
    private LangChain4jRecommendationService recommendationService;

    @Test
    void onlyReturnsDistinctActiveMoviesFromTheModelResponseAndHonorsLimit() {
        Movie first = movie(11L, "Arrival", true);
        Movie second = movie(12L, "Moon", true);
        Movie inactive = movie(13L, "Hidden", false);
        when(recommendationRepository.findTop50ByActiveTrueOrderByRatingDesc())
                .thenReturn(List.of(first, second, inactive));
        when(chatModel.generate(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn("12, 12, 999, 13, 11");

        AiRecommendationRequest request = new AiRecommendationRequest();
        request.setPreference("thoughtful science fiction");
        request.setLimit(2);

        AiRecommendationResponse response = recommendationService.recommend(request);

        assertEquals(List.of(12L, 11L), response.getRecommendations().stream()
                .map(item -> item.getId())
                .collect(java.util.stream.Collectors.toList()));
    }

    private Movie movie(Long id, String name, boolean active) {
        Movie movie = new Movie();
        movie.setId(id);
        movie.setName(name);
        movie.setGenre("Science Fiction");
        movie.setActive(active);
        return movie;
    }
}
