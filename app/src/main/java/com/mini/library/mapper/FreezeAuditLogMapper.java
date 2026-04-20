package com.mini.library.mapper;

import com.mini.library.domain.FreezeAuditLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FreezeAuditLogMapper {

    int insert(FreezeAuditLog log);
}
