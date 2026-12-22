package com.example.coursesys.service.selection;

import com.example.coursesys.dto.request.SubmitBidRequest;
import com.example.coursesys.dto.request.UpdateBidRequest;
import com.example.coursesys.dto.response.BidResponse;
import com.example.coursesys.dto.response.BidView;
import com.example.coursesys.dto.response.BidWithdrawResponse;

import java.util.List;

/**
 * 第 1/2 轮志愿与意愿值服务（设计文档 2.4、2.7、6.2、6.4、10.2 第 1 步）。
 *
 * <p>实现约定（第 2 步落地时遵守）：</p>
 * <ul>
 *     <li>写操作按“阶段读锁 → 学生锁 → 事务（锁内显式开启）”的固定顺序执行；
 *         投点不占座，不获取班级锁；</li>
 *     <li>只有第 1/2 轮当前轮次处于 BIDDING 时可写，否则返回 {@code ROUND_NOT_OPEN}(409)；</li>
 *     <li>同一学生同一课程在本轮最多一条有效志愿；与已确认选课、本轮其他有效志愿
 *         均不得时间冲突（按课程号判断同课、按位图判断冲突）；</li>
 *     <li>意愿值校验基于 {@code student_round_account}，禁止透支与跨轮结转；</li>
 *     <li>学生结果可见性按轮次状态过滤：DRAWN 尚未发布时查看本轮志愿/结果返回
 *         {@code RESULT_NOT_PUBLISHED}(409)。</li>
 * </ul>
 */
public interface BidService {

    /**
     * 提交志愿（{@code POST /api/student/bids}）。
     *
     * @param studentId 当前登录学生 ID
     * @param request   轮次、教学班与意愿值
     * @return 新志愿信息与本轮剩余意愿值
     * @throws RuntimeException 业务冲突时由实现抛出统一业务异常：
     *                          {@code VALIDATION_ERROR}(400)、{@code ROUND_NOT_OPEN}(409)、
     *                          {@code NOT_FOUND}(404)、{@code COURSE_DUPLICATE}(409)、
     *                          {@code TIME_CONFLICT}(409)、{@code INSUFFICIENT_POINTS}(409)
     */
    BidResponse submitBid(long studentId, SubmitBidRequest request);

    /**
     * 修改志愿点数（{@code PUT /api/student/bids/{bidId}}）。
     *
     * <p>只允许修改当前 BIDDING 轮次中属于当前学生的 ACTIVE 志愿；按差额扣减/返还意愿值。</p>
     *
     * @param studentId 当前登录学生 ID
     * @param bidId     志愿 ID
     * @param request   新的点数
     * @return 修改后的志愿信息与剩余意愿值
     * @throws RuntimeException {@code VALIDATION_ERROR}(400)、{@code BID_NOT_FOUND}(409)、
     *                          {@code ROUND_NOT_OPEN}(409)、{@code INSUFFICIENT_POINTS}(409)
     */
    BidResponse updateBid(long studentId, long bidId, UpdateBidRequest request);

    /**
     * 撤回志愿（{@code DELETE /api/student/bids/{bidId}}）。
     *
     * <p>只在 BIDDING 状态、志愿为当前学生的 ACTIVE 志愿时允许；撤回后立即返还本轮已占用的意愿值。</p>
     *
     * @param studentId 当前登录学生 ID
     * @param bidId     志愿 ID
     * @return 撤回结果与剩余意愿值
     * @throws RuntimeException {@code BID_NOT_FOUND}(409)、{@code ROUND_NOT_OPEN}(409)
     */
    BidWithdrawResponse withdrawBid(long studentId, long bidId);

    /**
     * 查看某轮自己的志愿（{@code GET /api/student/bids?roundNo={n}}）。
     *
     * <p>已发布轮次包含 WON/LOST 状态、权重快照与名次；
     * 该轮处于 DRAWN 且尚未发布时返回 {@code RESULT_NOT_PUBLISHED}(409)。</p>
     *
     * @param studentId 当前登录学生 ID
     * @param roundNo   轮次号（1 或 2）
     * @return 当前学生在该轮的志愿列表，按志愿 ID 升序
     * @throws RuntimeException {@code ROUND_NOT_OPEN}(409) 或 {@code RESULT_NOT_PUBLISHED}(409)
     */
    List<BidView> listBids(long studentId, int roundNo);

    /**
     * 查看某轮已发布的结果（{@code GET /api/student/results?roundNo={n}}）。
     *
     * <p>只允许查看已 PUBLISHED 的第 1/2 轮；DRAWN 尚未发布返回 {@code RESULT_NOT_PUBLISHED}(409)。
     * 返回字段与 {@link #listBids} 保持一致，便于前端复用列表组件。</p>
     *
     * @param studentId 当前登录学生 ID
     * @param roundNo   轮次号（1 或 2）
     * @return 当前学生在该轮已发布的中签/落选结果
     * @throws RuntimeException {@code ROUND_NOT_OPEN}(409) 或 {@code RESULT_NOT_PUBLISHED}(409)
     */
    List<BidView> listResults(long studentId, int roundNo);
}
