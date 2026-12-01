package com.revisia.course_service.web;

import com.revisia.course_service.model.Course;
import com.revisia.course_service.service.CourseService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    public record CourseDto(Long id, String title, String fileName, int length, Instant createdAt) {
        static CourseDto from(Course c) {
            return new CourseDto(c.getId(), c.getTitle(), c.getFileName(),
                    c.getContent() == null ? 0 : c.getContent().length(), c.getCreatedAt());
        }
    }

    private final CourseService service;

    public CourseController(CourseService service) { this.service = service; }

    private Long userId(Jwt jwt) { return ((Number) jwt.getClaim("userId")).longValue(); }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CourseDto upload(@RequestParam String title,
                            @RequestParam MultipartFile file,
                            @AuthenticationPrincipal Jwt jwt) throws IOException {
        return CourseDto.from(service.upload(title, file, userId(jwt)));
    }

    @GetMapping
    public List<CourseDto> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.byTeacher(userId(jwt)).stream().map(CourseDto::from).toList();
    }

    @GetMapping("/{id}")
    public CourseDto one(@PathVariable Long id) { return CourseDto.from(service.get(id)); }

    @GetMapping("/{id}/text")
    public String text(@PathVariable Long id) { return service.get(id).getContent(); }

    @GetMapping("/{id}/file")
    public ResponseEntity<FileSystemResource> file(@PathVariable Long id) {
        Course c = service.get(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + c.getFileName() + "\"")
                .body(new FileSystemResource(c.getStoredPath()));
    }
}