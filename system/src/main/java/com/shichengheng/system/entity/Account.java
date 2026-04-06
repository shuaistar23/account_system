package com.shichengheng.system.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("account")  // 指定映射的表名
public class Account {

    @TableId(type = IdType.AUTO)  // 主键自增
    private Long id;

    private Long userId;

    private String accountType;    // SAVING, FIXED

    private BigDecimal balance;    // 余额

    private String status;         // NORMAL, FROZEN

    @Version  // 乐观锁版本号，更新时自动+1
    private Integer version;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
