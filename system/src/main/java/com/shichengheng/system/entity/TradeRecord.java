package com.shichengheng.system.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("trade_record")
public class TradeRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tradeNo;         // 唯一流水号

    private Long outAccountId;      // 转出账户ID，0表示充值

    private Long inAccountId;       // 转入账户ID

    private BigDecimal amount;      // 金额

    private String tradeType;       // TRANSFER, RECHARGE

    private String status;          // INIT, SUCCESS, FAIL

    private String remark;          // 备注

    private LocalDateTime createTime;
}