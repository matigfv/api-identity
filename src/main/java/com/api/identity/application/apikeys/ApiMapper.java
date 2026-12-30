package com.api.identity.application.apikeys;

import com.api.identity.domain.apikeys.Api;
import com.api.identity.dto.apikeys.ApiDTO;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ApiMapper {

    List<ApiDTO> toDTOs(List<Api> apis);
}
