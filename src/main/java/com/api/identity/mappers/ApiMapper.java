package com.api.identity.mappers;

import com.api.identity.entities.Api;
import com.api.identity.records.api.ApiDTO;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ApiMapper {

    List<ApiDTO> toDTOs(List<Api> apis);
}
