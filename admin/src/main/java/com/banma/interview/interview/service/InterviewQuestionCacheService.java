package com.banma.interview.interview.service;

import com.banma.interview.interview.api.io.req.DemeanorScoreDTO;
import com.banma.interview.interview.api.io.resp.RadarChartDTO;
import com.banma.interview.interview.service.model.InterviewFlowState;
import com.banma.interview.interview.service.model.InterviewTurnLog;

import java.util.List;
import java.util.Map;

/**
 * 面试题缓存服务接口
 */
public interface InterviewQuestionCacheService {
    
    /**
     * 缓存面试题到Redis
     * @param sessionId 会话ID
     * @param questions 面试题列表
     */
    void cacheInterviewQuestions(String sessionId, List<String> questions);
    
    /**
     * 缓存面试建议到Redis
     * @param sessionId 会话ID
     * @param suggestions 建议列表
     */
    void cacheInterviewSuggestions(String sessionId, List<String> suggestions);
    
    /**
     * 缓存简历评分到Redis
     * @param sessionId 会话ID
     * @param resumeScore 简历评分
     */
    void cacheResumeScore(String sessionId, Integer resumeScore);
    
    /**
     * 缓存神态管理评分到Redis
     * @param sessionId 会话ID
     * @param demeanorScore 神态管理评分
     */
    void cacheDemeanorScore(String sessionId, Integer demeanorScore);
    
    /**
     * 获取会话的面试题
     * @param sessionId 会话ID
     * @return 题号和题目的映射
     */
    Map<String, String> getSessionInterviewQuestions(String sessionId);
    
    /**
     * 获取会话的面试建议
     * @param sessionId 会话ID
     * @return 建议编号和建议内容的映射
     */
    Map<String, String> getSessionInterviewSuggestions(String sessionId);
    
    /**
     * 获取会话的简历评分
     * @param sessionId 会话ID
     * @return 简历评分
     */
    Integer getSessionResumeScore(String sessionId);

    /**
     * 缓存简历抽取上下文（结构化信息）。
     * @param sessionId 会话ID
     * @param resumeContext 简历上下文
     */
    void cacheResumeContext(String sessionId, Map<String, Object> resumeContext);

    /**
     * 获取会话的简历抽取上下文（结构化信息）。
     * @param sessionId 会话ID
     * @return 简历上下文
     */
    Map<String, Object> getSessionResumeContext(String sessionId);
    
    /**
     * 获取会话的神态管理评分
     * @param sessionId 会话ID
     * @return 神态管理评分
     */
    Integer getSessionDemeanorScore(String sessionId);

    /**
     * 缓存当前会话的一道追问题目
     * @param sessionId 会话 id
     * @param questionNumber 追问题号，如 1-F1
     * @param questionContent 题目内容
     */
    void cacheFollowUpQuestion(String sessionId, String questionNumber, String questionContent);

    /**
     * 获取会话已缓存的追问题目
     * @param sessionId 会话 id
     * @return 追问题目映射
     */
    Map<String, String> getSessionFollowUpQuestions(String sessionId);
    
    /**
     * 根据题号获取题目
     * @param sessionId 会话ID
     * @param questionNumber 题号
     * @return 题目内容
     */
    String getQuestionByNumber(String sessionId, String questionNumber);
    
    /**
     * 清除会话的面试题缓存
     * @param sessionId 会话ID
     */
    void clearSessionQuestions(String sessionId);
    
    /**
     * 清除会话的面试建议缓存
     * @param sessionId 会话ID
     */
    void clearSessionSuggestions(String sessionId);
    
    /**
     * 获取会话当前总分
     * @param sessionId 会话ID
     * @return 总分
     */
    Integer getSessionTotalScore(String sessionId);
    
    /**
     * 累加会话分数
     * @param sessionId 会话ID
     * @param score 本次得分
     * @return 累加后的总分
     */
    Integer addSessionScore(String sessionId, Integer score);
    
    /**
     * 重置会话分数
     * @param sessionId 会话ID
     */
    void resetSessionScore(String sessionId);
    
    /**
     * 获取雷达图数据
     * @param sessionId 会话ID
     * @return 雷达图数据
     */
    RadarChartDTO getRadarChartData(String sessionId);
    
    /**
     * 缓存神态评分详细数据到Redis
     * @param sessionId 会话ID
     * @param panicLevel 慌乱度
     * @param seriousnessLevel 严肃程度
     * @param emoticonHandling 表情处理
     * @param compositeScore 综合得分
     */
    void cacheDemeanorScoreDetails(String sessionId, Integer panicLevel, Integer seriousnessLevel, 
                                   Integer emoticonHandling, Integer compositeScore);
    
    /**
     * 获取会话神态评分详细数据
     * @param sessionId 会话ID
     * @return 神态评分详细数据
     */
    DemeanorScoreDTO getSessionDemeanorScoreDetails(String sessionId);
    
    /**
     * 从数据库加载面试题到缓存
     * 优先使用JSON格式数据，如果不存在则使用List格式数据
     * @param sessionId 会话ID
     */
    void loadInterviewQuestionsFromDatabase(String sessionId);
    
    /**
     * 从数据库加载面试建议到缓存
     * 优先使用JSON格式数据，如果不存在则使用List格式数据
     * @param sessionId 会话ID
     */
    void loadInterviewSuggestionsFromDatabase(String sessionId);
    
    /**
     * 从数据库加载简历评分到缓存
     * @param sessionId 会话ID
     */
    void loadResumeScoreFromDatabase(String sessionId);
    
    /**
     * 缓存面试方向到Redis
     * @param sessionId 会话ID
     * @param interviewDirection 面试方向
     */
    void cacheInterviewDirection(String sessionId, String interviewDirection);
    
    /**
     * 获取会话的面试方向
     * @param sessionId 会话ID
     * @return 面试方向
     */
    String getSessionInterviewDirection(String sessionId);

    /**
     * 初始化会话的面试流程状态
     * @param sessionId 会话 id
     * @param totalQuestions 主问题总数
     */
    void initInterviewFlow(String sessionId, Integer totalQuestions);

    /**
     * 获取面试流程状态
     * @param sessionId 会话 id
     * @return 流程状态，不存在时返回 null
     */
    InterviewFlowState getInterviewFlow(String sessionId);

    /**
     * 更新面试流程状态
     * @param sessionId 会话 id
     * @param status 流程状态
     */
    void updateInterviewFlowStatus(String sessionId, String status);

    /**
     * 当前主问题的追问次数加一
     * @param sessionId 会话 id
     * @return 更新后的流程状态
     */
    InterviewFlowState incrementFollowUpCount(String sessionId);

    /**
     * 针对当前主问题进入一道追问题目
     * @param sessionId 会话 id
     * @param questionNumber 追问题号
     * @return 更新后的流程状态
     */
    InterviewFlowState startFollowUpQuestion(String sessionId, String questionNumber);

    /**
     * 推进到下一道主问题
     * @param sessionId 会话 id
     * @return 更新后的流程状态
     */
    InterviewFlowState advanceToNextQuestion(String sessionId);

    /**
     * 标记面试已完成
     * @param sessionId 会话 id
     * @return 更新后的流程状态
     */
    InterviewFlowState markInterviewCompleted(String sessionId);

    /**
     * 恢复面试流程状态（补偿动作）。
     * @param sessionId 会话 id
     * @param flowState 目标流程状态
     */
    void restoreInterviewFlow(String sessionId, InterviewFlowState flowState);

    /**
     * 记录请求 id 以实现幂等
     * @param sessionId 会话 id
     * @param requestId 客户端请求 id
     * @return 是新的请求 id 时返回 true
     */
    boolean markAnswerRequestProcessed(String sessionId, String requestId);

    /**
     * 追加一条面试轮次日志到缓存
     * @param sessionId 会话 id
     * @param turnData 轮次数据
     */
    void appendInterviewTurn(String sessionId, InterviewTurnLog turnData);

    /**
     * 按 requestId 幂等地追加一条面试轮次日志
     * @param sessionId 会话 id
     * @param turnData 轮次数据
     * @return 追加成功或同一 requestId 重复追加时返回 true
     */
    boolean appendInterviewTurnIfAbsent(String sessionId, InterviewTurnLog turnData);

    /**
     * 查询缓存中的面试轮次日志列表
     * @param sessionId 会话 id
     * @return 轮次日志列表
     */
    List<InterviewTurnLog> getInterviewTurns(String sessionId);
}
