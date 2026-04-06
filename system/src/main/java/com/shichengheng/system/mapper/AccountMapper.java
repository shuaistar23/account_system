package com.shichengheng.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shichengheng.system.dto.TransactionQueryRequest;
import com.shichengheng.system.entity.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;

@Mapper
public interface AccountMapper extends BaseMapper<Account> {

    /**
     * 扣减余额（乐观锁）
     * @param id 账户ID
     * @param amount 扣减金额
     * @param version 旧版本号
     * @return 影响行数（0表示失败）
     */
    @Update("UPDATE account SET balance = balance - #{amount}, version = version + 1 " +
            "WHERE id = #{id} AND balance >= #{amount} AND version = #{version}")
    int decreaseBalance(@Param("id") Long id,
                        @Param("amount") BigDecimal amount,
                        @Param("version") Integer version);

    /**
     * 增加余额
     * @param id 账户ID
     * @param amount 增加金额
     * @return 影响行数
     */
    @Update("UPDATE account SET balance = balance + #{amount} WHERE id = #{id}")
    int increaseBalance(@Param("id") Long id,
                        @Param("amount") BigDecimal amount);

}
