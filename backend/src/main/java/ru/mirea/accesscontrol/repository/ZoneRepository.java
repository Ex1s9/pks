package ru.mirea.accesscontrol.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.accesscontrol.domain.Zone;

public interface ZoneRepository extends JpaRepository<Zone, Long> {
    Optional<Zone> findByNameIgnoreCase(String name);
    List<Zone> findByNameIn(Collection<String> names);
}
