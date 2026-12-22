package com.example.coursesys.service.selection;

import com.example.coursesys.dto.response.DrawResponse;
import com.example.coursesys.dto.response.RoundActionResponse;

/**
 * 活动与轮次状态机的手动动作服务（设计文档 2.8、6.2、6.4、10.2 第 1 步）。
 *
 * <p>实现约定（第 2 步落地时遵守）：</p>
 * <ul>
 *     <li>由 {@code AdminRoundController} 调用；管理员鉴权由 Controller/Security 完成，
 *         操作人 ID 作为 {@code operatorId} 传入，用于写 {@code admin_action_log}；</li>
 *     <li>先获取 {@code PhaseGuard} 阶段写锁，再开启数据库事务（先锁后事务）；</li>
 *     <li>把库中活动与三轮状态装入 {@link RoundStateMachine.State}，调用
 *         {@link RoundStateMachine#apply} 校验前置条件并计算目标状态；</li>
 *     <li>前置条件不满足时抛出 {@code ROUND_STATE_CONFLICT}(409)，
 *         整个事务回滚，不产生部分数据变更；重复点击因状态已变化而被拒绝；</li>
 *     <li>开始第 1 轮前还须校验课程数据已导入；开始第 1/2 轮时为全体学生初始化
 *         本轮 100 点账户（第 2 轮重新发放，不结转上一轮余额）；</li>
 *     <li>开始第 3 轮时初始化名额快照与课表快照（{@code SeatTable}、
 *         {@code StudentScheduleCache}）；结束第 3 轮时清空快照。</li>
 * </ul>
 */
public interface RoundService {

    /**
     * 开始指定轮次。
     *
     * <p>第 1 轮：DRAFT → RUNNING，第 1 轮 NOT_STARTED → BIDDING；
     * 第 2 轮：需第 1 轮已 PUBLISHED，第 2 轮 NOT_STARTED → BIDDING；
     * 第 3 轮：需第 2 轮已 PUBLISHED，第 3 轮 NOT_STARTED → GRABBING。</p>
     *
     * @param roundNo    1、2 或 3
     * @param operatorId 执行动作的教务用户 ID
     * @return 动作后的轮次与活动状态
     */
    RoundActionResponse startRound(int roundNo, long operatorId);

    /**
     * 结束指定轮次：第 1/2 轮 BIDDING → CLOSED；第 3 轮 GRABBING → CLOSED，
     * 同时活动 RUNNING → FINISHED。
     *
     * @param roundNo    1、2 或 3
     * @param operatorId 执行动作的教务用户 ID
     * @return 动作后的轮次与活动状态
     */
    RoundActionResponse closeRound(int roundNo, long operatorId);

    /**
     * 发布第 1/2 轮结果：DRAWN → PUBLISHED。
     *
     * <p>发布前学生端不可见本轮结果；发布后 {@code GET /api/student/bids}、
     * {@code GET /api/student/results} 才能返回本轮数据。</p>
     *
     * @param roundNo    1 或 2
     * @param operatorId 执行动作的教务用户 ID
     * @return 动作后的轮次与活动状态
     */
    RoundActionResponse publishRound(int roundNo, long operatorId);

    /**
     * 执行第 1/2 轮抽签：CLOSED → DRAWN。
     *
     * <p>在阶段写锁与单个事务内调用 {@code LotteryService#draw(roundNo)} 结算，
     * 写入中签/落选结果后把轮次置为 DRAWN；任一步失败则整体回滚到 CLOSED，
     * 教务可重试。抽签完成后学生端仍不可见，直到调用 {@link #publishRound}。</p>
     *
     * @param roundNo    1 或 2
     * @param operatorId 执行动作的教务用户 ID
     * @return 抽签后的轮次状态与志愿统计
     */
    DrawResponse drawRound(int roundNo, long operatorId);
}
