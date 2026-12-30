package com.api.identity.application.apikeys;

import com.api.identity.domain.apikeys.Api;
import com.api.identity.dto.apikeys.ApiDTO;
import com.api.identity.domain.apikeys.ApiRepository;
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
