package com.church.website.service;

import com.church.website.entity.MinistryPhoto;
import com.church.website.exception.EntityNotFoundException;
import com.church.website.repository.MinistryPhotoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * 사역 소개 사진 비즈니스 로직 서비스.
 *
 * <p>실제 이미지 파일은 {@code file.upload.dir} 디렉토리에 저장하고,
 * DB에는 웹에서 접근 가능한 URL 경로만 저장한다.
 * 파일 검증·삭제 규칙은 {@link UploadFolder}에 있다.
 *
 * <p>옛 파일은 DB 커밋이 끝난 뒤에 지운다. 커밋이 실패하면 옛 파일이 남고 새로 올린 파일을 지운다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MinistryPhotoService {

    private final MinistryPhotoRepository ministryPhotoRepository;

    // application.properties의 file.upload.dir 값 (사역 사진 저장 디렉토리)
    @Value("${file.upload.dir}")
    private String uploadDir;

    private UploadFolder files() {
        return UploadFolder.images(uploadDir, "/uploads/ministry/");
    }

    /**
     * 사역 사진 파일을 서버에 저장하고 접근 URL을 반환한다.
     *
     * @return "/uploads/ministry/파일명.확장자" 형태의 URL. null 또는 빈 파일이면 null 반환.
     * @throws IllegalArgumentException 허용되지 않는 MIME 타입 또는 확장자일 때
     */
    public String saveFile(MultipartFile file) throws IOException {
        return files().save(file);
    }

    /** 사역 사진 파일을 바로 지운다. /uploads/ministry/ 밖을 가리키는 경로는 무시한다. */
    public void deleteFile(String photoUrl) {
        files().delete(photoUrl);
    }

    /** 활성화된 사진만 표시 순서대로 반환한다. 공개 페이지에서 사용한다. */
    @Transactional(readOnly = true)
    public List<MinistryPhoto> getActivePhotos() {
        return ministryPhotoRepository.findByIsActiveTrueOrderByDisplayOrderAsc();
    }

    /** 전체 사진을 표시 순서대로 반환한다. 관리자 목록에서 사용한다. */
    @Transactional(readOnly = true)
    public List<MinistryPhoto> getAllPhotos() {
        return ministryPhotoRepository.findAllByOrderByDisplayOrderAsc();
    }

    /**
     * ID로 단건 조회.
     *
     * @throws EntityNotFoundException 해당 id가 존재하지 않으면 발생
     */
    @Transactional(readOnly = true)
    public MinistryPhoto getPhotoById(Long id) {
        return ministryPhotoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("사역 사진을 찾을 수 없습니다."));
    }

    /** 사역 사진 신규 등록. */
    @Transactional
    public MinistryPhoto createPhoto(MinistryPhoto photo) {
        log.info("사역 사진 등록: {}", photo.getTitle());
        files().replaceAfterTx(null, photo.getPhotoUrl());
        return ministryPhotoRepository.save(photo);
    }

    /** 사역 사진 수정. 새 파일이 업로드된 경우에만 기존 파일을 교체한다. */
    @Transactional
    public MinistryPhoto updatePhoto(Long id, MinistryPhoto updated, String newPhotoUrl) {
        MinistryPhoto photo = getPhotoById(id);
        photo.setCategory(updated.getCategory());
        photo.setTitle(updated.getTitle());
        photo.setDescription(updated.getDescription());
        if (newPhotoUrl != null && !newPhotoUrl.isBlank()) {
            files().replaceAfterTx(photo.getPhotoUrl(), newPhotoUrl);
            photo.setPhotoUrl(newPhotoUrl);
        }
        photo.setDisplayOrder(updated.getDisplayOrder());
        photo.setIsActive(updated.getIsActive());
        log.info("사역 사진 수정: {}", photo.getTitle());
        return ministryPhotoRepository.save(photo);
    }

    /** 사역 사진 삭제. 사진 파일은 DB 커밋이 끝난 뒤에 지운다. */
    @Transactional
    public void deletePhoto(Long id) {
        MinistryPhoto photo = getPhotoById(id);
        log.info("사역 사진 삭제: {}", photo.getTitle());
        files().replaceAfterTx(photo.getPhotoUrl(), null);
        ministryPhotoRepository.delete(photo);
    }

    /** 전체 사역 사진 건수. 관리자 대시보드 통계에 사용한다. */
    @Transactional(readOnly = true)
    public long getTotalCount() {
        return ministryPhotoRepository.count();
    }
}
