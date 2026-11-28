package com.banma.interview.common.config;

import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.SerializationConfig;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Jackson 全局配置：把「id 类 Long 字段」序列化成字符串。
 *
 * <p><b>为什么需要</b>：主键是 19 位大整数
 * 超出 JavaScript 的 {@code Number.MAX_SAFE_INTEGER}（2^53 ≈ 9×10^15，16 位）。
 */
@Configuration
public class JacksonConfig {

    /**
     * 注册「id 类 Long → String」的序列化修饰器。
     *
     * <p>用 {@code postConfigurer} 而不是 {@code serializers(...)}：后者只能按类型整体替换
     * Long 的序列化器（会误伤 fileSize），而这里要按「字段名」精确匹配。</p>
     */
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer idLongToStringCustomizer() {
        return builder -> builder.postConfigurer(mapper ->
                mapper.setSerializerFactory(
                        mapper.getSerializerFactory().withSerializerModifier(new IdLongToStringModifier())
                )
        );
    }

    /**
     * 序列化修饰器：扫描每个 Bean 的属性列表，命中「Long/long 且名字以 id 结尾」就换成字符串序列化器。
     */
    static class IdLongToStringModifier extends BeanSerializerModifier {

        @Override
        public List<BeanPropertyWriter> changeProperties(SerializationConfig config,
                                                         BeanDescription beanDesc,
                                                         List<BeanPropertyWriter> writers) {
            for (BeanPropertyWriter writer : writers) {
                Class<?> rawType = writer.getType().getRawClass();
                // 同时覆盖装箱类型与基本类型：DTO 目前都是 Long，但防止将来有人写成 long
                boolean isLong = rawType == Long.class || rawType == long.class;
                if (isLong && writer.getName().toLowerCase().endsWith("id")) {
                    writer.assignSerializer(ToStringSerializer.instance);
                }
            }
            return writers;
        }
    }
}
