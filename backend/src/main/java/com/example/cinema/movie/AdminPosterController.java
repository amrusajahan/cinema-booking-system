package com.example.cinema.movie;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/movies/{id}/poster")   // inherits the /api/admin/** ADMIN rule from Step 8
public class AdminPosterController {

    private final PosterService posterService;

    public AdminPosterController(PosterService posterService) {
        this.posterService = posterService;
    }

    // PUT, not POST: the movie has at most one poster, and sending it again replaces it (idempotent in effect).
    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public MovieResponse upload(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return posterService.upload(id, file);
    }

    @DeleteMapping
    public MovieResponse remove(@PathVariable Long id) {
        return posterService.remove(id);
    }
}