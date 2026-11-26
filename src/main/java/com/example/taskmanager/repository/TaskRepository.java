package com.example.taskmanager.repository;

import com.example.taskmanager.entity.Task;
import com.example.taskmanager.entity.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskRepository extends JpaRepository<Task, Long> {

    @Query("""
        select t
        from Task t
        where (:keyword is null
            or lower(t.title) like lower(concat('%', :keyword, '%'))
            or lower(coalesce(t.description, '')) like lower(concat('%', :keyword, '%')))
          and (:status is null or t.status = :status)
        """)
    Page<Task> search(@Param("keyword") String keyword, @Param("status") TaskStatus status, Pageable pageable);
}
