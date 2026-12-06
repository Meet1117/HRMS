package com.meetech.hrms.auth.mapper;

import java.util.List;
import java.util.Map;

import com.meetech.hrms.auth.dto.CurrentUserResponse;
import com.meetech.hrms.auth.entity.User;

import org.mapstruct.Mapper;

@Mapper
public interface UserMapper {

    CurrentUserResponse toCurrentUserResponse(User user, List<String> roles, Map<String, String> permissions);
}
