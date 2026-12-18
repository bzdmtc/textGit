package com.example.smart_learning.permission.repository;

import com.example.smart_learning.permission.entity.SysDept;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SysDeptRepository extends JpaRepository<SysDept, Long> {

    List<SysDept> findAllByOrderBySortAscIdAsc();
}
