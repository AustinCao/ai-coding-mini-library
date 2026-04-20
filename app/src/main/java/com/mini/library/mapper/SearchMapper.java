package com.mini.library.mapper;

import com.mini.library.domain.BookDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SearchMapper {

    /**
     * 按书名或 ISBN 模糊分页检索（对应 CASESPEC §4 UC-04）。
     * keyword 同时匹配 title LIKE '%keyword%' 和 isbn LIKE '%keyword%'。
     * 禁止 SELECT *；offset 由调用方做上限保护（CASESPEC §5 约束 5）。
     */
    List<BookDO> searchByKeyword(@Param("keyword") String keyword,
                                 @Param("offset")  int offset,
                                 @Param("size")    int size);

    int countByKeyword(@Param("keyword") String keyword);
}
