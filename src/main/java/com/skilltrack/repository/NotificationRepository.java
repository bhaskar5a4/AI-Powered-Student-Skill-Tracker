package com.skilltrack.repository;

import com.skilltrack.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByUser_IdOrderByCreatedAtDesc(Long userId);

    List<Notification> findByUser_IdAndReadFalseOrderByCreatedAtDesc(Long userId);

    long countByUser_IdAndReadFalse(Long userId);

    boolean existsByUser_IdAndTitle(Long userId, String title);

    @Modifying
    @Transactional
    void deleteByUser_Id(Long userId);
}
