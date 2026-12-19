package com.example.smart_learning.common.log;

import com.example.smart_learning.permission.service.AuditService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.context.expression.BeanFactoryResolver;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;


//操作日志切面：@Around("@annotation(operationLog)")，执行前后求值 SpEL 并落库
/**
 * 操作日志切面：拦截 @OperationLog 注解方法，统一完成
 * 变更前后快照采集（SpEL）→ 调用 AuditService 落库（sys_audit_log）并写入 audit.log。
 * 审计失败只记录错误日志，不影响主业务返回。
 */
@Aspect
@Component
public class OperationLogAspect {

    private static final Logger log = LoggerFactory.getLogger(OperationLogAspect.class);

    private final AuditService auditService;
    private final BeanFactory beanFactory;
    private final ExpressionParser parser = new SpelExpressionParser();
    private final ParameterNameDiscoverer parameterNameDiscoverer = new DefaultParameterNameDiscoverer();

    public OperationLogAspect(AuditService auditService, BeanFactory beanFactory) {
        this.auditService = auditService;
        this.beanFactory = beanFactory;
    }

    @Around("@annotation(operationLog)")
    public Object around(ProceedingJoinPoint joinPoint, OperationLog operationLog) throws Throwable {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        Object[] args = joinPoint.getArgs();

        // 1. 方法执行前采集变更前快照
        Object before = evaluate(operationLog.before(),
                buildContext(method, args, null), "before");

        // 2. 执行业务方法
        Object result = joinPoint.proceed();

        // 3. 方法执行后采集目标 ID 与变更后快照
        EvaluationContext afterContext = buildContext(method, args, result);
        Object targetId = evaluate(operationLog.targetId(), afterContext, "targetId");
        Object after = evaluate(operationLog.after(), afterContext, "after");

        // 4. 写入数据库审计表 + audit.log；审计异常不影响业务结果
        try {
            auditService.record(operationLog.action(), operationLog.targetType(), targetId, before, after);
        } catch (Exception ex) {
            log.error("操作日志记录失败 action={} targetType={} targetId={}",
                    operationLog.action(), operationLog.targetType(), targetId, ex);
        }
        return result;
    }

    private EvaluationContext buildContext(Method method, Object[] args, Object result) {
        StandardEvaluationContext context = new StandardEvaluationContext();
        context.setBeanResolver(new BeanFactoryResolver(beanFactory));
        String[] parameterNames = parameterNameDiscoverer.getParameterNames(method);
        for (int i = 0; i < args.length; i++) {
            if (parameterNames != null && i < parameterNames.length) {
                context.setVariable(parameterNames[i], args[i]);
            }
            context.setVariable("p" + i, args[i]);
        }
        context.setVariable("result", result);
        return context;
    }

    private Object evaluate(String expression, EvaluationContext context, String name) {
        if (expression == null || expression.isBlank()) {
            return null;
        }
        try {
            return parser.parseExpression(expression).getValue(context);
        } catch (Exception ex) {
            log.warn("操作日志 SpEL 求值失败 {}={}: {}", name, expression, ex.getMessage());
            return null;
        }
    }
}
