package com.analyzer.service;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentParserService {

    private static final long MAX_FILE_BYTES = 25L * 1024 * 1024; // 25MB

    public String extractText(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty. Please provide a non-empty PDF, DOCX, or TXT file.");
        }

        if (file.getSize() > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("File exceeds maximum allowed size of 25MB.");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || filename.trim().isEmpty()) {
            throw new IllegalArgumentException("File name cannot be empty.");
        }

        String lowerCaseName = filename.trim().toLowerCase();
        String extracted;

        if (lowerCaseName.endsWith(".pdf")) {
            extracted = extractTextFromPdf(file);
        } else if (lowerCaseName.endsWith(".docx")) {
            extracted = extractTextFromDocx(file.getInputStream());
        } else if (lowerCaseName.endsWith(".txt")) {
            extracted = new String(file.getBytes(), StandardCharsets.UTF_8);
        } else {
            throw new IllegalArgumentException(
                    "Unsupported file type: " + filename
                    + ". Only PDF, DOCX, and TXT are supported."
            );
        }

        if (extracted == null || extracted.trim().isEmpty()) {
            throw new IllegalArgumentException("No readable text could be extracted from '" + filename + "'. Ensure the document is not scanned-only or empty.");
        }

        return extracted.trim();
    }

    private String extractTextFromPdf(MultipartFile file) throws Exception {
        byte[] pdfBytes = file.getBytes();
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            if (document.isEncrypted()) {
                throw new IllegalArgumentException("Encrypted or password-protected PDF files are not supported.");
            }
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Unable to read PDF file. The document may be corrupted or invalid.");
        }
    }

    private String extractTextFromDocx(InputStream inputStream) throws Exception {
        try (XWPFDocument document = new XWPFDocument(inputStream);
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        } catch (Exception e) {
            throw new IllegalArgumentException("Unable to read DOCX file. The document may be corrupted or not a valid .docx archive.");
        }
    }
}
