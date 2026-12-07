package com.banma.interview.agent.application;

import com.banma.interview.agent.dao.entity.AgentPropertiesDO;
import com.banma.interview.common.convention.exception.ClientException;
import com.banma.interview.agent.application.cache.AgentPropertiesCache;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BusinessAgentResolverTest {

    @Test
    void shouldResolveConfiguredAgentNameFirst() {
        BusinessAgentBindingProperties properties = new BusinessAgentBindingProperties();
        properties.setInterviewDemeanor("神态分析官");

        AgentPropertiesCache agentPropertiesLoader = mock(AgentPropertiesCache.class);
        AgentPropertiesDO agentProperties = new AgentPropertiesDO();
        agentProperties.setId(9L);
        agentProperties.setAgentName("神态分析官");
        when(agentPropertiesLoader.getByAgentName("神态分析官")).thenReturn(agentProperties);

        BusinessAgentResolver resolver = new BusinessAgentResolver(properties, agentPropertiesLoader);
        AgentPropertiesDO resolved = resolver.resolveRequired(BusinessAgentScene.INTERVIEW_DEMEANOR);

        assertEquals(9L, resolved.getId());
        assertEquals("神态分析官", resolved.getAgentName());
    }

    @Test
    void shouldFallbackToBuiltinAgentAliasWhenConfiguredNameIsInvalid() {
        BusinessAgentBindingProperties properties = new BusinessAgentBindingProperties();
        properties.setInterviewAnswerEvaluation("不存在的评分官");

        AgentPropertiesCache agentPropertiesLoader = mock(AgentPropertiesCache.class);
        AgentPropertiesDO agentProperties = new AgentPropertiesDO();
        agentProperties.setId(8L);
        agentProperties.setAgentName("面试答案评分官");
        when(agentPropertiesLoader.getByAgentName("不存在的评分官")).thenReturn(null);
        when(agentPropertiesLoader.getByAgentName("面试答案评分官")).thenReturn(agentProperties);

        BusinessAgentResolver resolver = new BusinessAgentResolver(properties, agentPropertiesLoader);
        AgentPropertiesDO resolved = resolver.resolveRequired(BusinessAgentScene.INTERVIEW_ANSWER_EVALUATION);

        assertEquals(8L, resolved.getId());
        assertEquals("面试答案评分官", resolved.getAgentName());
    }

    @Test
    void shouldFailWhenNoConfiguredOrBuiltinAgentExists() {
        BusinessAgentBindingProperties properties = new BusinessAgentBindingProperties();
        properties.setGeneralAgentChat("不存在的通用智能体");

        AgentPropertiesCache agentPropertiesLoader = mock(AgentPropertiesCache.class);
        when(agentPropertiesLoader.getByAgentName("不存在的通用智能体")).thenReturn(null);
        when(agentPropertiesLoader.getByAgentName("通用智能体")).thenReturn(null);

        BusinessAgentResolver resolver = new BusinessAgentResolver(properties, agentPropertiesLoader);

        assertThrows(
                ClientException.class,
                () -> resolver.resolveRequired(BusinessAgentScene.GENERAL_AGENT_CHAT)
        );
    }
}
