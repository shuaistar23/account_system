package com.shichengheng.system;

import com.shichengheng.system.entity.Account;
import com.shichengheng.system.mapper.AccountMapper;
import com.shichengheng.system.mapper.TradeRecordMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.math.BigDecimal;
import java.util.List;

@SpringBootTest
class SystemApplicationTests {

    @Autowired
    private AccountMapper accountMapper;

    @Autowired
    private TradeRecordMapper tradeRecordMapper;

    @Test
    void testMapper() {
        // 1. 查询所有账户
        List<Account> accounts = accountMapper.selectList(null);
        System.out.println("====== 账户列表 ======");
        for (Account acc : accounts) {
            System.out.println("ID: " + acc.getId() + 
                               ", 余额: " + acc.getBalance() + 
                               ", 版本号: " + acc.getVersion());
        }

        // 2. 如果至少有一个账户，尝试扣减余额（测试乐观锁）
        if (!accounts.isEmpty()) {
            Account first = accounts.get(0);
            Long id = first.getId();
            BigDecimal currentBalance = first.getBalance();
            Integer version = first.getVersion();

            // 扣减 10 元（假设余额足够）
            BigDecimal amount = new BigDecimal("10");
            int rows = accountMapper.decreaseBalance(id, amount, version);
            System.out.println("扣减结果: " + (rows > 0 ? "成功" : "失败（余额不足或版本冲突）"));

            // 再次查询，查看余额和版本号变化
            Account updated = accountMapper.selectById(id);
            System.out.println("更新后余额: " + updated.getBalance() + ", 版本号: " + updated.getVersion());
        } else {
            System.out.println("没有账户数据，请先执行第3天的 SQL 插入测试数据");
        }

        // 3. 验证 tradeRecordMapper 是否可用（可选）
        System.out.println("TradeRecordMapper 注入成功，可进行流水表操作");
    }
}