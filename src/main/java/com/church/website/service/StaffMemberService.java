package com.church.website.service;

import com.church.website.entity.StaffMember;
import com.church.website.exception.EntityNotFoundException;
import com.church.website.repository.StaffMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StaffMemberService {

    private final StaffMemberRepository staffMemberRepository;

    @Value("${file.upload.people.dir}")
    private String uploadDir;

    private UploadFolder files() {
        return UploadFolder.images(uploadDir, "/uploads/people/");
    }

    @Transactional(readOnly = true)
    public List<StaffMember> getActive() {
        return staffMemberRepository.findByIsActiveTrueOrderByDisplayOrderAsc();
    }

    @Transactional(readOnly = true)
    public List<StaffMember> getAll() {
        return staffMemberRepository.findAllByOrderByDisplayOrderAsc();
    }

    @Transactional(readOnly = true)
    public StaffMember getById(Long id) {
        return staffMemberRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("교역자를 찾을 수 없습니다."));
    }

    @Transactional
    public StaffMember create(StaffMember member) {
        member.setDisplayOrder((int) staffMemberRepository.count());
        files().replaceAfterTx(null, member.getPhotoUrl());
        return staffMemberRepository.save(member);
    }

    @Transactional
    public StaffMember update(Long id, StaffMember updated, String newPhotoUrl) {
        StaffMember member = getById(id);
        member.setName(updated.getName());
        member.setRole(updated.getRole());
        member.setMinistry(updated.getMinistry());
        member.setBio(updated.getBio());
        member.setIsActive(updated.getIsActive());

        if (newPhotoUrl != null && !newPhotoUrl.isBlank()) {
            files().replaceAfterTx(member.getPhotoUrl(), newPhotoUrl);
            member.setPhotoUrl(newPhotoUrl);
        }
        return staffMemberRepository.save(member);
    }

    @Transactional
    public void delete(Long id) {
        StaffMember member = getById(id);
        files().replaceAfterTx(member.getPhotoUrl(), null);
        staffMemberRepository.delete(member);
    }

    @Transactional
    public void moveUp(Long id) {
        move(id, -1);
    }

    @Transactional
    public void moveDown(Long id) {
        move(id, 1);
    }

    private void move(Long id, int delta) {
        List<StaffMember> all = staffMemberRepository.findAllByOrderByDisplayOrderAsc();
        if (DisplayOrder.move(all, id, delta, StaffMember::getId, StaffMember::setDisplayOrder)) {
            staffMemberRepository.saveAll(all);
        }
    }

    public String savePhoto(MultipartFile file) throws IOException {
        return files().save(file);
    }

    public void deletePhoto(String photoUrl) {
        files().delete(photoUrl);
    }
}
