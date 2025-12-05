package controller;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import Service.BookmarkToFootnoteConverterService;

import java.io.IOException;

@Controller
public class FileUploadController {

    @Autowired
    private BookmarkToFootnoteConverterService converterService;

    @GetMapping("/")
    public String uploadForm() {
        return "upload";
    }

    @PostMapping("/convert")
    public ResponseEntity<ByteArrayResource> convertAndDownload(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        try {
            // Convert the file
            byte[] inputBytes = file.getBytes();
            byte[] outputBytes = converterService.convertBookmarksToFootnotes(inputBytes);

            // Prepare filename
            String originalName = file.getOriginalFilename();
            String outputFileName = (originalName != null && originalName.endsWith(".xml"))
                ? "converted_" + originalName
                : "converted_document.xml";

            // Return as downloadable file
            ByteArrayResource resource = new ByteArrayResource(outputBytes);

            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + outputFileName + "\"")
                .contentType(MediaType.APPLICATION_XML)
                .contentLength(outputBytes.length)
                .body(resource);

        } catch (IOException e) {
            throw new RuntimeException("Failed to process file: " + e.getMessage(), e);
        }
    }
}