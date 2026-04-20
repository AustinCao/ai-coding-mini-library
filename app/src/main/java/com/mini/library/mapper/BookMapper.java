package com.mini.library.mapper;

import com.mini.library.domain.BookDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BookMapper {

    BookDO selectById(@Param("id") Long id);

    /**
     * 原子扣减可借数量（CAS 防超卖）。
     * UPDATE book SET available_copies = available_copies - 1
     * WHERE id = #{id} AND available_copies > 0
     *
     * @return 影响行数：1 成功，0 库存不足（并发扣完）
     */
    int decrAvailableCopies(@Param("id") Long id);

    /**
     * 归还时可借数量 +1。
     */
    int incrAvailableCopies(@Param("id") Long id);
}
