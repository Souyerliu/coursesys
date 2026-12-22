package com.example.coursesys.service.lottery;

/**
 * 第 1/2 轮加权无放回抽签服务（设计文档 2.4.3、6.5、10.2 第 1 步）。
 *
 * <p>结算规则：按教学班分别处理 ACTIVE 志愿；{@code available = capacity - enrolled_count -
 * pending_release_count}，{@code k = min(available, activeBidCount)}；若需要淘汰，则对每个志愿
 * 计算权重 {@code w = points} 与 {@code key = -ln(u) / w}（{@code u ∈ (0,1)}），按 key 从小到大取前 k 名。
 * 这等价于 Efraimidis-Spirakis 算法用 {@code u^(1/w)} 从大到小排序，意愿值越高越容易中签。
 * 写入 {@code weight_snapshot}、{@code result_rank} 与 WON/LOST；中签生成来源为 LOTTERY 的
 * CONFIRMED 选课并累加 {@code enrolled_count}，落选返还本轮意愿值；全过程不跨轮结转意愿值。</p>
 *
 * <p>调用约定：由 {@code RoundService#drawRound} 在阶段写锁 + 单个数据库事务中、且轮次已满足
 * CLOSED 前置条件后调用；本服务不修改轮次状态（CLOSED → DRAWN 由 RoundService 完成），
 * 失败时由外层事务整体回滚。</p>
 */
public interface LotteryService {

    /**
     * 对指定轮次执行抽签结算。
     *
     * @param roundNo 轮次号（1 或 2）
     * @return 参与志愿数与中签/落选数量
     */
    LotteryDrawResult draw(int roundNo);
}
