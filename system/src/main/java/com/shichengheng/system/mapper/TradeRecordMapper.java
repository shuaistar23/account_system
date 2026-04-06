package com.shichengheng.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shichengheng.system.entity.TradeRecord;
import org.apache.ibatis.annotations.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Mapper
public interface TradeRecordMapper extends BaseMapper<TradeRecord> {
    // 继承 BaseMapper 后已有 insert、selectById、updateById 等方法，无需额外代码
    /**
     * 统计指定日期内每个账户的入账总额
     */
    @Select("SELECT in_account_id as accountId, SUM(amount) as totalIn " +
            "FROM trade_record " +
            "WHERE DATE(create_time) = #{date} AND status = 'SUCCESS' " +
            "GROUP BY in_account_id")
    List<Map<String, Object>> sumInByDate(@Param("date") LocalDate date);

    /**
     * 统计指定日期内每个账户的出账总额
     */
    @Select("SELECT out_account_id as accountId, SUM(amount) as totalOut " +
            "FROM trade_record " +
            "WHERE DATE(create_time) = #{date} AND status = 'SUCCESS' " +
            "GROUP BY out_account_id")
    List<Map<String, Object>> sumOutByDate(@Param("date") LocalDate date);

    /**
     * 分页查询账户流水（作为转出方或转入方）
     */
    @Select("SELECT * FROM trade_record WHERE out_account_id = #{accountId} OR in_account_id = #{accountId} ORDER BY create_time DESC")
    @Results(id = "TradeRecordMap", value = {
            @Result(property = "id", column = "id"),
            @Result(property = "tradeNo", column = "trade_no"),
            @Result(property = "outAccountId", column = "out_account_id"),
            @Result(property = "inAccountId", column = "in_account_id"),
            @Result(property = "amount", column = "amount"),
            @Result(property = "tradeType", column = "trade_type"),
            @Result(property = "status", column = "status"),
            @Result(property = "remark", column = "remark"),
            @Result(property = "createTime", column = "create_time")
    })
    List<TradeRecord> selectByAccountId(@Param("accountId") Long accountId, Page<TradeRecord> page);
}