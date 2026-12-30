package com.api.identity.infrastructure.apikeys;

import com.api.identity.domain.apikeys.Api;
import com.api.identity.domain.apikeys.ApiRepository;
import com.api.identity.infrastructure.apikeys.datasource.jpa.ApiJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaApiRepository implements ApiRepository {

    private final ApiJpaRepository jpa;

    @Override
    public List<Api> findAll() {
        return this.jpa.findAll();
    }

    @Override
    public Optional<Api> findByName(String name) {
        return this.jpa.findByName(name);
    }

    @Override
    public Api save(Api entity) {
        return this.jpa.save(entity);
    }
}
