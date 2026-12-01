package com.revisia.course_service.service;

import com.revisia.course_service.model.Course;
import com.revisia.course_service.repository.CourseRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;

@Service
public class CourseService {

    private final CourseRepository repo;
    private final Path uploadDir;

    public CourseService(CourseRepository repo, @Value("${app.upload-dir}") String uploadDir) throws IOException {
        this.repo = repo;
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath();
        Files.createDirectories(this.uploadDir);
    }

    public Course upload(String title, MultipartFile file, Long teacherId) throws IOException {
        if (file.isEmpty() || !"application/pdf".equals(file.getContentType()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le fichier doit être un PDF");

        // 1. Enregistrer le fichier sur le disque
        Path target = uploadDir.resolve(UUID.randomUUID() + ".pdf");
        file.transferTo(target);

        // 2. Extraire le texte avec PDFBox
        String text;
        try (PDDocument doc = Loader.loadPDF(target.toFile())) {
            text = new PDFTextStripper().getText(doc);
        }
        if (text.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Aucun texte trouvé dans le PDF");

        // 3. Sauvegarder en base
        Course c = new Course();
        c.setTitle(title);
        c.setTeacherId(teacherId);
        c.setFileName(file.getOriginalFilename());
        c.setStoredPath(target.toString());
        c.setContent(text);
        return repo.save(c);
    }

    public List<Course> byTeacher(Long teacherId) {
        return repo.findByTeacherIdOrderByCreatedAtDesc(teacherId);
    }

    public Course get(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Cours introuvable"));
    }
}