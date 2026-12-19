package com.example.smart_learning.common.log;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

//自定义操作日志注解：action / targetType / targetId / before / after（SpEL）

/**
 * 操作日志注解：标记在需要记录操作审计的方法上，由 {@link OperationLogAspect} 统一采集。
 * 表达式均为 SpEL，可引用方法参数名、#result（方法返回值）以及 Spring Bean（如 @groupService.forAudit(#id)）。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperationLog {

    /** 动作，如 GROUP_UPDATE */
    String action();

    /** 目标类型，如 GROUP */
    String targetType();

    /** 目标 ID 表达式，如 "#result.id" 或 "#id" */
    String targetId() default "";

    /** 变更前快照表达式，在方法执行前求值；为空表示无变更前数据 */
    String before() default "";

    /** 变更后快照表达式，在方法执行后求值；默认取方法返回值 */
    String after() default "#result";
}
