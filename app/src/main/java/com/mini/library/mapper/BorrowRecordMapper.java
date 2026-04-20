package com.mini.library.mapper;

import com.mini.library.domain.BorrowRecordDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BorrowRecordMapper {

    int insert(BorrowRecordDO record);

    BorrowRecordDO selectById(@Param("id") Long id);

    /**
     * 统计指定读者超期天数超过 overdueDays 的 BORROWED 记录数量。
     * 用于读者冻结（UC-05）判据。
     */
    int countOverdue(@Param("readerId") Long readerId, @Param("overdueDays") int overdueDays);

    int updateStatus(@Param("id") Long id, @Param("status") String status,
                     @Param("returnTime") java.time.LocalDateTime returnTime);
}
