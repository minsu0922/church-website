package com.church.website.service;

import com.church.website.entity.Department;
import com.church.website.exception.EntityNotFoundException;
import com.church.website.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    @Transactional(readOnly = true)
    public List<Department> getActive() {
        return departmentRepository.findByIsActiveTrueOrderByDisplayOrderAsc();
    }

    @Transactional(readOnly = true)
    public List<Department> getAll() {
        return departmentRepository.findAllByOrderByDisplayOrderAsc();
    }

    @Transactional(readOnly = true)
    public Department getById(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("부서를 찾을 수 없습니다."));
    }

    @Transactional
    public Department create(Department department) {
        List<Department> all = departmentRepository.findAllByOrderByDisplayOrderAsc();
        department.setDisplayOrder(all.isEmpty() ? 0 : all.size());
        return departmentRepository.save(department);
    }

    @Transactional
    public Department update(Long id, Department updated) {
        Department dept = getById(id);
        dept.setName(updated.getName());
        dept.setWorshipTime(updated.getWorshipTime());
        dept.setLocation(updated.getLocation());
        dept.setStaffInCharge(updated.getStaffInCharge());
        dept.setDescription(updated.getDescription());
        dept.setIsActive(updated.getIsActive());
        return departmentRepository.save(dept);
    }

    @Transactional
    public void moveUp(Long id) {
        move(id, -1);
    }

    @Transactional
    public void moveDown(Long id) {
        move(id, 1);
    }

    @Transactional
    public void delete(Long id) {
        departmentRepository.deleteById(id);
    }

    private void move(Long id, int delta) {
        List<Department> all = departmentRepository.findAllByOrderByDisplayOrderAsc();
        if (DisplayOrder.move(all, id, delta, Department::getId, Department::setDisplayOrder)) {
            departmentRepository.saveAll(all);
        }
    }
}
