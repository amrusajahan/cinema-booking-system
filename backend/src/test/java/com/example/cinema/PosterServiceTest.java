package com.example.cinema;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.cinema.common.BadRequestException;
import com.example.cinema.common.ResourceNotFoundException;
import com.example.cinema.movie.AdminMovieService;
import com.example.cinema.movie.PosterService;
import com.example.cinema.movie.PosterStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class PosterServiceTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};

    @Mock PosterStorage storage;
    @Mock AdminMovieService movies;
    PosterService service;

    @BeforeEach
    void setUp() {
        service = new PosterService(storage, movies, 2 * 1024 * 1024);
    }

    private static MockMultipartFile file(byte[] content) {
        return new MockMultipartFile("file", "whatever-name.png", "image/png", content);
    }

    @Test
    void emptyFile_isRejectedBeforeAnythingIsStored() {
        assertThatThrownBy(() -> service.upload(1L, file(new byte[0]))).isInstanceOf(BadRequestException.class);
        verify(storage, never()).store(anyString(), any());
    }

    @Test
    void oversizedFile_isRejected() {
        assertThatThrownBy(() -> service.upload(1L, file(new byte[3_000_000]))).isInstanceOf(BadRequestException.class);
        verify(storage, never()).store(anyString(), any());
    }

    @Test
    void aFileThatIsNotReallyAnImage_isRejectedWhateverItIsCalled() {
        assertThatThrownBy(() -> service.upload(1L, file("<script>".getBytes()))).isInstanceOf(BadRequestException.class);
        verify(storage, never()).store(anyString(), any());
    }

    @Test
    void success_storesUnderOurOwnKey_thenPointsTheMovieAtIt() {
        service.upload(1L, file(PNG));

        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(storage).store(key.capture(), eq(PNG));
        assertThat(key.getValue()).matches("[0-9a-f-]{36}\\.png").doesNotContain("whatever-name");
        verify(movies).replacePoster(1L, key.getValue());
    }

    @Test
    void ifTheDatabaseStepFails_theNewFileIsRemoved() {
        when(movies.replacePoster(eq(9L), anyString())).thenThrow(new ResourceNotFoundException("Movie", 9L));

        assertThatThrownBy(() -> service.upload(9L, file(PNG))).isInstanceOf(ResourceNotFoundException.class);

        ArgumentCaptor<String> stored = ArgumentCaptor.forClass(String.class);
        verify(storage).store(stored.capture(), any());
        verify(storage).delete(stored.getValue());   // no orphan left behind
    }
}