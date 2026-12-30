package com.api.identity.infrastructure.apikeys.datasource.jpa;

import com.api.identity.domain.apikeys.Api;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ApiJpaRepository extends JpaRepository<Api, Long> {
    Optional<Api> findByName(String name);
}
