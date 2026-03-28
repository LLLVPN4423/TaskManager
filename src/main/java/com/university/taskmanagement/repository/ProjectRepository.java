package com.university.taskmanagement.repository;

import com.university.taskmanagement.model.Project;
import com.university.taskmanagement.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findByOwner(User owner);
}

