package ru.mirea.accesscontrol.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.accesscontrol.domain.Person;

public interface PersonRepository extends JpaRepository<Person, Long> {
}
