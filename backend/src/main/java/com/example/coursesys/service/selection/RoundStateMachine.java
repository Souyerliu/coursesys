package com.example.coursesys.service.selection;

import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.enums.RoundAction;
import com.example.coursesys.enums.RoundState;

import java.util.Objects;

/**
 * 选课活动与三个轮次的纯内存状态机，对应设计文档 2.8.1、2.8.2、2.8.3 与 10.2 第 1 步。
 *
 * <p>该状态机不访问数据库、不依赖 Spring，所有前置条件校验都在 {@link #apply(State, int, RoundAction)}
 * 中完成。RoundService 的实现负责把数据库中的活动状态与三个轮次状态装入 {@link State}，
 * 调用本状态机得到目标状态，再在同一事务中落库。</p>
 *
 * <p>前置条件中的“课程数据已导入”（开始第 1 轮前）不属于轮次状态条件，
 * 由 RoundService 单独校验。</p>
 */
public final class RoundStateMachine {

    private RoundStateMachine() {
    }

    /**
     * 状态机输入输出共用的不可变状态快照：活动状态 + 三个轮次状态。
     */
    public record State(CampaignState campaignState,
                        RoundState round1State,
                        RoundState round2State,
                        RoundState round3State) {

        public State {
            Objects.requireNonNull(campaignState, "campaignState");
            Objects.requireNonNull(round1State, "round1State");
            Objects.requireNonNull(round2State, "round2State");
            Objects.requireNonNull(round3State, "round3State");
        }

        /**
         * @param roundNo 1、2 或 3
         * @return 对应轮次的当前状态
         */
        public RoundState roundState(int roundNo) {
            return switch (roundNo) {
                case 1 -> round1State;
                case 2 -> round2State;
                case 3 -> round3State;
                default -> throw new IllegalArgumentException("roundNo 必须为 1、2 或 3，实际为 " + roundNo);
            };
        }
    }

    /**
     * 活动初始状态：DRAFT，三轮均为 NOT_STARTED。
     */
    public static State initialState() {
        return new State(CampaignState.DRAFT,
                RoundState.NOT_STARTED, RoundState.NOT_STARTED, RoundState.NOT_STARTED);
    }

    /**
     * 执行一个教务动作并返回新状态，不修改入参（{@link State} 为不可变 record）。
     *
     * <p>规则严格对应设计文档 2.8.2：</p>
     * <ul>
     *     <li>开始第 1 轮：活动 DRAFT + 第 1 轮 NOT_STARTED → 活动 RUNNING + 第 1 轮 BIDDING；</li>
     *     <li>开始第 2 轮：活动 RUNNING + 第 1 轮 PUBLISHED + 第 2 轮 NOT_STARTED → 第 2 轮 BIDDING；</li>
     *     <li>开始第 3 轮：活动 RUNNING + 第 2 轮 PUBLISHED + 第 3 轮 NOT_STARTED → 第 3 轮 GRABBING；</li>
     *     <li>结束第 1/2 轮：BIDDING → CLOSED；</li>
     *     <li>抽签（仅第 1/2 轮）：CLOSED → DRAWN；</li>
     *     <li>发布（仅第 1/2 轮）：DRAWN → PUBLISHED；</li>
     *     <li>结束第 3 轮：GRABBING → CLOSED，同时活动 RUNNING → FINISHED；</li>
     *     <li>放号（仅第 3 轮）：GRABBING 状态下允许，状态保持不变。</li>
     * </ul>
     *
     * @param current 当前状态
     * @param roundNo 动作作用的轮次（1、2、3）
     * @param action  教务动作
     * @return 动作执行后的状态
     * @throws IllegalRoundTransitionException 当前状态不满足动作的前置条件
     */
    public static State apply(State current, int roundNo, RoundAction action) {
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(action, "action");
        if (roundNo < 1 || roundNo > 3) {
            throw new IllegalArgumentException("roundNo 必须为 1、2 或 3，实际为 " + roundNo);
        }

        return switch (action) {
            case START -> onStart(current, roundNo);
            case CLOSE -> onClose(current, roundNo);
            case DRAW -> onDraw(current, roundNo);
            case PUBLISH -> onPublish(current, roundNo);
            case RELEASE_PENDING -> onReleasePending(current, roundNo);
        };
    }

    private static State onStart(State current, int roundNo) {
        RoundState currentRound = current.roundState(roundNo);
        return switch (roundNo) {
            case 1 -> {
                require(current.campaignState() == CampaignState.DRAFT
                                && currentRound == RoundState.NOT_STARTED,
                        roundNo, RoundAction.START, current,
                        "活动处于 DRAFT 且第 1 轮处于 NOT_STARTED");
                yield new State(CampaignState.RUNNING, RoundState.BIDDING,
                        current.round2State(), current.round3State());
            }
            case 2 -> {
                require(current.campaignState() == CampaignState.RUNNING
                                && current.round1State() == RoundState.PUBLISHED
                                && currentRound == RoundState.NOT_STARTED,
                        roundNo, RoundAction.START, current,
                        "活动处于 RUNNING、第 1 轮已 PUBLISHED 且第 2 轮处于 NOT_STARTED");
                yield new State(current.campaignState(), current.round1State(), RoundState.BIDDING,
                        current.round3State());
            }
            case 3 -> {
                require(current.campaignState() == CampaignState.RUNNING
                                && current.round2State() == RoundState.PUBLISHED
                                && currentRound == RoundState.NOT_STARTED,
                        roundNo, RoundAction.START, current,
                        "活动处于 RUNNING、第 2 轮已 PUBLISHED 且第 3 轮处于 NOT_STARTED");
                yield new State(current.campaignState(), current.round1State(), current.round2State(),
                        RoundState.GRABBING);
            }
            default -> throw new IllegalArgumentException("roundNo 必须为 1、2 或 3，实际为 " + roundNo);
        };
    }

    private static State onClose(State current, int roundNo) {
        RoundState currentRound = current.roundState(roundNo);
        if (roundNo == 3) {
            require(current.campaignState() == CampaignState.RUNNING
                            && currentRound == RoundState.GRABBING,
                    roundNo, RoundAction.CLOSE, current,
                    "活动处于 RUNNING 且第 3 轮处于 GRABBING");
            return new State(CampaignState.FINISHED,
                    current.round1State(), current.round2State(), RoundState.CLOSED);
        }
        require(currentRound == RoundState.BIDDING,
                roundNo, RoundAction.CLOSE, current, "当前轮次处于 BIDDING");
        return roundNo == 1
                ? new State(current.campaignState(), RoundState.CLOSED,
                current.round2State(), current.round3State())
                : new State(current.campaignState(), current.round1State(), RoundState.CLOSED,
                current.round3State());
    }

    private static State onDraw(State current, int roundNo) {
        require(roundNo != 3, roundNo, RoundAction.DRAW, current, "仅第 1、2 轮支持抽签");
        require(current.campaignState() == CampaignState.RUNNING
                        && current.roundState(roundNo) == RoundState.CLOSED,
                roundNo, RoundAction.DRAW, current, "活动处于 RUNNING 且当前轮次处于 CLOSED");
        return roundNo == 1
                ? new State(current.campaignState(), RoundState.DRAWN,
                current.round2State(), current.round3State())
                : new State(current.campaignState(), current.round1State(), RoundState.DRAWN,
                current.round3State());
    }

    private static State onPublish(State current, int roundNo) {
        require(roundNo != 3, roundNo, RoundAction.PUBLISH, current, "仅第 1、2 轮支持发布结果");
        require(current.campaignState() == CampaignState.RUNNING
                        && current.roundState(roundNo) == RoundState.DRAWN,
                roundNo, RoundAction.PUBLISH, current, "活动处于 RUNNING 且当前轮次处于 DRAWN");
        return roundNo == 1
                ? new State(current.campaignState(), RoundState.PUBLISHED,
                current.round2State(), current.round3State())
                : new State(current.campaignState(), current.round1State(), RoundState.PUBLISHED,
                current.round3State());
    }

    private static State onReleasePending(State current, int roundNo) {
        require(roundNo == 3
                        && current.campaignState() == CampaignState.RUNNING
                        && current.roundState(3) == RoundState.GRABBING,
                roundNo, RoundAction.RELEASE_PENDING, current,
                "第 3 轮处于 GRABBING 且活动处于 RUNNING");
        // 放号不改变轮次与活动状态；待释放名额的清零、批次记录和名额快照回补由 ReleaseService 完成。
        return current;
    }

    private static void require(boolean condition,
                                int roundNo,
                                RoundAction action,
                                State current,
                                String requirement) {
        if (!condition) {
            throw new IllegalRoundTransitionException(roundNo, action, current.campaignState(),
                    current.roundState(roundNo), requirement);
        }
    }
}
