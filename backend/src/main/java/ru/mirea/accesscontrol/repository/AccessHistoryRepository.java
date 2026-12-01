package ru.mirea.accesscontrol.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.accesscontrol.domain.AccessHistory;

public interface AccessHistoryRepository extends JpaRepository<AccessHistory, Long> {
}
