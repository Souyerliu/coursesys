package com.example.coursesys.selection;

import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.enums.RoundAction;
import com.example.coursesys.enums.RoundState;
import com.example.coursesys.service.selection.IllegalRoundTransitionException;
import com.example.coursesys.service.selection.RoundStateMachine;
import org.junit.jupiter.api.Test;

import static com.example.coursesys.enums.CampaignState.DRAFT;
import static com.example.coursesys.enums.CampaignState.FINISHED;
import static com.example.coursesys.enums.CampaignState.RUNNING;
import static com.example.coursesys.enums.RoundAction.CLOSE;
import static com.example.coursesys.enums.RoundAction.DRAW;
import static com.example.coursesys.enums.RoundAction.PUBLISH;
import static com.example.coursesys.enums.RoundAction.RELEASE_PENDING;
import static com.example.coursesys.enums.RoundAction.START;
import static com.example.coursesys.enums.RoundState.BIDDING;
import static com.example.coursesys.enums.RoundState.CLOSED;
import static com.example.coursesys.enums.RoundState.DRAWN;
import static com.example.coursesys.enums.RoundState.GRABBING;
import static com.example.coursesys.enums.RoundState.NOT_STARTED;
import static com.example.coursesys.enums.RoundState.PUBLISHED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 状态机单元测试：对应设计文档 2.8.2 的手动动作表与 2.8.3 的状态机图。
 */
class RoundStateMachineTest {

    @Test
    void initial_state_is_draft_with_all_rounds_not_started() {
        assertState(RoundStateMachine.initialState(), DRAFT,
                NOT_STARTED, NOT_STARTED, NOT_STARTED);
    }

    @Test
    void full_three_round_flow_follows_design_document() {
        RoundStateMachine.State state = RoundStateMachine.initialState();

        state = RoundStateMachine.apply(state, 1, START);
        assertState(state, RUNNING, BIDDING, NOT_STARTED, NOT_STARTED);

        state = RoundStateMachine.apply(state, 1, CLOSE);
        assertState(state, RUNNING, CLOSED, NOT_STARTED, NOT_STARTED);

        state = RoundStateMachine.apply(state, 1, DRAW);
        assertState(state, RUNNING, DRAWN, NOT_STARTED, NOT_STARTED);

        state = RoundStateMachine.apply(state, 1, PUBLISH);
        assertState(state, RUNNING, PUBLISHED, NOT_STARTED, NOT_STARTED);

        state = RoundStateMachine.apply(state, 2, START);
        assertState(state, RUNNING, PUBLISHED, BIDDING, NOT_STARTED);

        state = RoundStateMachine.apply(state, 2, CLOSE);
        assertState(state, RUNNING, PUBLISHED, CLOSED, NOT_STARTED);

        state = RoundStateMachine.apply(state, 2, DRAW);
        assertState(state, RUNNING, PUBLISHED, DRAWN, NOT_STARTED);

        state = RoundStateMachine.apply(state, 2, PUBLISH);
        assertState(state, RUNNING, PUBLISHED, PUBLISHED, NOT_STARTED);

        state = RoundStateMachine.apply(state, 3, START);
        assertState(state, RUNNING, PUBLISHED, PUBLISHED, GRABBING);

        RoundStateMachine.State afterRelease = RoundStateMachine.apply(state, 3, RELEASE_PENDING);
        assertSame(state, afterRelease);
        assertState(afterRelease, RUNNING, PUBLISHED, PUBLISHED, GRABBING);

        state = RoundStateMachine.apply(afterRelease, 3, CLOSE);
        assertState(state, FINISHED, PUBLISHED, PUBLISHED, CLOSED);
    }

    @Test
    void start_round_2_requires_round_1_published() {
        RoundStateMachine.State bidding = RoundStateMachine.apply(
                RoundStateMachine.initialState(), 1, START);
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(bidding, 2, START));

        RoundStateMachine.State drawn = RoundStateMachine.apply(
                RoundStateMachine.apply(bidding, 1, CLOSE), 1, DRAW);
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(drawn, 2, START));

        RoundStateMachine.State published = RoundStateMachine.apply(drawn, 1, PUBLISH);
        RoundStateMachine.State round2 = RoundStateMachine.apply(published, 2, START);
        assertState(round2, RUNNING, PUBLISHED, BIDDING, NOT_STARTED);
    }

    @Test
    void start_round_3_requires_round_2_published() {
        RoundStateMachine.State round2Drawn = round2Drawn();
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(round2Drawn, 3, START));

        RoundStateMachine.State round2Published = RoundStateMachine.apply(round2Drawn, 2, PUBLISH);
        RoundStateMachine.State round3 = RoundStateMachine.apply(round2Published, 3, START);
        assertState(round3, RUNNING, PUBLISHED, PUBLISHED, GRABBING);
    }

    @Test
    void actions_require_correct_preceding_state() {
        RoundStateMachine.State initial = RoundStateMachine.initialState();

        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(initial, 1, CLOSE));
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(initial, 1, DRAW));
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(initial, 1, PUBLISH));

        RoundStateMachine.State bidding = RoundStateMachine.apply(initial, 1, START);
        // 重复点击“开始第 1 轮”必须被拒绝，避免重复初始化
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(bidding, 1, START));
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(bidding, 1, DRAW));
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(bidding, 1, PUBLISH));

        RoundStateMachine.State closed = RoundStateMachine.apply(bidding, 1, CLOSE);
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(closed, 1, CLOSE));
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(closed, 1, PUBLISH));

        RoundStateMachine.State drawn = RoundStateMachine.apply(closed, 1, DRAW);
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(drawn, 1, DRAW));

        RoundStateMachine.State published = RoundStateMachine.apply(drawn, 1, PUBLISH);
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(published, 1, PUBLISH));
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(published, 1, CLOSE));
    }

    @Test
    void third_round_supports_only_start_release_and_close() {
        RoundStateMachine.State round3 = RoundStateMachine.apply(round2Published(), 3, START);

        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(round3, 3, DRAW));
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(round3, 3, PUBLISH));

        RoundStateMachine.State closed = RoundStateMachine.apply(round3, 3, CLOSE);
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(closed, 3, START));
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(closed, 3, RELEASE_PENDING));
    }

    @Test
    void release_pending_is_only_allowed_while_round_3_is_grabbing() {
        RoundStateMachine.State initial = RoundStateMachine.initialState();
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(initial, 3, RELEASE_PENDING));

        RoundStateMachine.State round2Published = round2Published();
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(round2Published, 1, RELEASE_PENDING));
        assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(round2Published, 2, RELEASE_PENDING));

        RoundStateMachine.State round3 = RoundStateMachine.apply(round2Published, 3, START);
        // 放号可重复执行：状态保持不变
        RoundStateMachine.State once = RoundStateMachine.apply(round3, 3, RELEASE_PENDING);
        RoundStateMachine.State twice = RoundStateMachine.apply(once, 3, RELEASE_PENDING);
        assertSame(round3, twice);
    }

    @Test
    void closing_round_3_finishes_the_campaign_but_earlier_close_does_not() {
        RoundStateMachine.State round1Closed = RoundStateMachine.apply(
                RoundStateMachine.apply(RoundStateMachine.initialState(), 1, START), 1, CLOSE);
        assertState(round1Closed, RUNNING, CLOSED, NOT_STARTED, NOT_STARTED);

        RoundStateMachine.State round2Closed = RoundStateMachine.apply(
                RoundStateMachine.apply(round1Published(), 2, START), 2, CLOSE);
        assertState(round2Closed, RUNNING, PUBLISHED, CLOSED, NOT_STARTED);

        RoundStateMachine.State round3 = RoundStateMachine.apply(round2Published(), 3, START);
        RoundStateMachine.State finished = RoundStateMachine.apply(round3, 3, CLOSE);
        assertState(finished, FINISHED, PUBLISHED, PUBLISHED, CLOSED);
    }

    @Test
    void illegal_round_number_is_rejected() {
        RoundStateMachine.State initial = RoundStateMachine.initialState();
        assertThrows(IllegalArgumentException.class,
                () -> RoundStateMachine.apply(initial, 0, START));
        assertThrows(IllegalArgumentException.class,
                () -> RoundStateMachine.apply(initial, 4, START));
        assertThrows(IllegalArgumentException.class, () -> initial.roundState(4));
    }

    @Test
    void exception_carries_current_state_details() {
        RoundStateMachine.State bidding = RoundStateMachine.apply(
                RoundStateMachine.initialState(), 1, START);

        IllegalRoundTransitionException ex = assertThrows(IllegalRoundTransitionException.class,
                () -> RoundStateMachine.apply(bidding, 2, START));

        assertEquals(2, ex.getRoundNo());
        assertEquals(START, ex.getAction());
        assertEquals(RUNNING, ex.getCurrentCampaignState());
        assertEquals(NOT_STARTED, ex.getCurrentRoundState());
        assertTrue(ex.getMessage().contains("START"));
    }

    @Test
    void applying_an_action_does_not_mutate_the_input_state() {
        RoundStateMachine.State initial = RoundStateMachine.initialState();
        RoundStateMachine.apply(initial, 1, START);
        assertState(initial, DRAFT, NOT_STARTED, NOT_STARTED, NOT_STARTED);
    }

    private static RoundStateMachine.State round2Drawn() {
        RoundStateMachine.State state = round1Published();
        state = RoundStateMachine.apply(state, 2, START);
        state = RoundStateMachine.apply(state, 2, CLOSE);
        return RoundStateMachine.apply(state, 2, DRAW);
    }

    private static RoundStateMachine.State round2Published() {
        return RoundStateMachine.apply(round2Drawn(), 2, PUBLISH);
    }

    private static RoundStateMachine.State round1Published() {
        RoundStateMachine.State state = RoundStateMachine.initialState();
        state = RoundStateMachine.apply(state, 1, START);
        state = RoundStateMachine.apply(state, 1, CLOSE);
        state = RoundStateMachine.apply(state, 1, DRAW);
        return RoundStateMachine.apply(state, 1, PUBLISH);
    }

    private static void assertState(RoundStateMachine.State state,
                                    CampaignState campaignState,
                                    RoundState round1,
                                    RoundState round2,
                                    RoundState round3) {
        assertEquals(campaignState, state.campaignState());
        assertEquals(round1, state.roundState(1));
        assertEquals(round2, state.roundState(2));
        assertEquals(round3, state.roundState(3));
    }
}
