package com.cdac.flowflix;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import com.cdac.flowflix.controller.VideoController;
import com.cdac.flowflix.model.Movie;
import com.cdac.flowflix.service.MovieService;
import com.cdac.flowflix.storage.VideoStorage;

class VideoControllerS3Test {
    @Test
    void streamsRequestedByteRangeFromCloudStorage() throws IOException {
        MovieService movieService = mock(MovieService.class);
        VideoStorage videoStorage = mock(VideoStorage.class);
        Movie movie = new Movie();
        movie.setVideo("video.mp4");
        when(movieService.findOne(1L)).thenReturn(movie);
        when(videoStorage.getVideoSize("video.mp4")).thenReturn(4L);
        when(videoStorage.getVideoStream("video.mp4", 1L, 2L))
                .thenReturn(new ByteArrayInputStream(new byte[] {1, 2}));

        VideoController controller = new VideoController();
        ReflectionTestUtils.setField(controller, "movieService", movieService);
        ReflectionTestUtils.setField(controller, "videoStorage", videoStorage);

        ResponseEntity<InputStreamResource> response =
                controller.streamVideo(1L, "bytes=1-2");

        assertEquals(206, response.getStatusCodeValue());
        assertEquals("bytes 1-2/4", response.getHeaders().getFirst("Content-Range"));
        assertArrayEquals(new byte[] {1, 2}, response.getBody().getInputStream().readAllBytes());
    }
}
