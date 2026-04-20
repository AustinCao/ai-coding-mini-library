package com.mini.library.mapper;

import com.mini.library.domain.ReaderDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ReaderMapper {

    ReaderDO selectById(@Param("id") Long id);

    int updateStatus(@Param("id") Long id, @Param("status") String status);
}
