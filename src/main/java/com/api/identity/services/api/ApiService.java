package com.api.identity.services.api;

import com.api.identity.entities.Api;
import com.api.identity.mappers.ApiMapper;
import com.api.identity.records.api.ApiDTO;
import com.api.identity.repositories.ApiRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ApiService {

    private final ApiRepository apiRepository;
    private final ApiMapper apiMapper;

    @Transactional(readOnly = true)
    public List<ApiDTO> findAll() {
        return apiMapper.toDTOs(apiRepository.findAll());
    }

    @Transactional
    public Api getOrCreate(String name) {
        return apiRepository.findByName(name)
                .orElseGet(() -> apiRepository.save(Api.builder().name(name).build()));
    }
}
