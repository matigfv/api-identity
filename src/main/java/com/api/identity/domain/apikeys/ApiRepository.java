package com.api.identity.domain.apikeys;

import java.util.List;
import java.util.Optional;

public interface ApiRepository {

    List<Api> findAll();

    Optional<Api> findByName(String name);

    Api save(Api entity);
}
