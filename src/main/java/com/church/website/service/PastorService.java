package com.church.website.service;

import com.church.website.entity.Pastor;
import com.church.website.repository.PastorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PastorService {

    private final PastorRepository pastorRepository;

    @Value("${file.upload.people.dir}")
    private String uploadDir;

    private UploadFolder files() {
        return UploadFolder.images(uploadDir, "/uploads/people/");
    }

    @Transactional(readOnly = true)
    public Optional<Pastor> getActive() {
        return pastorRepository.findFirstByIsActiveTrueOrderByIdDesc();
    }

    @Transactional
    public Pastor save(Pastor updated, String newPhotoUrl) {
        Pastor pastor = pastorRepository.findFirstByIsActiveTrueOrderByIdDesc()
                .orElse(new Pastor());
        if (updated.getName() != null && !updated.getName().isBlank())
            pastor.setName(updated.getName());
        if (updated.getRole() != null && !updated.getRole().isBlank())
            pastor.setRole(updated.getRole());
        pastor.setGreeting(updated.getGreeting());
        pastor.setIsActive(true);

        if (newPhotoUrl != null && !newPhotoUrl.isBlank()) {
            files().replaceAfterTx(pastor.getPhotoUrl(), newPhotoUrl);
            pastor.setPhotoUrl(newPhotoUrl);
        }
        return pastorRepository.save(pastor);
    }

    public String savePhoto(MultipartFile file) throws IOException {
        return files().save(file);
    }

    public void deletePhoto(String photoUrl) {
        files().delete(photoUrl);
    }
}
