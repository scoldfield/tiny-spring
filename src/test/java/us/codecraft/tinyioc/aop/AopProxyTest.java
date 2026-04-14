package us.codecraft.tinyioc.aop;

import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.junit.Assert;
import org.junit.Test;

import java.lang.reflect.Method;

/**
 * Tests that exercise the core AOP proxy infrastructure:
 * {@link AdvisedSupport}, {@link AbstractAopProxy} (via its concrete
 * subclasses {@link JdkDynamicAopProxy} and {@link Cglib2AopProxy}),
 * {@link AspectJExpressionPointcutAdvisor} (which implements {@link Advisor}),
 * and {@link ProxyFactory}.
 */
public class AopProxyTest {

    // ----- simple service interface & implementation used by the tests -----

    public interface GreetingService {
        String greet(String name);
    }

    public static class GreetingServiceImpl implements GreetingService {
        @Override
        public String greet(String name) {
            return "Hello, " + name;
        }
    }

    // ----- recording interceptor that wraps the original return value -----

    /**
     * A {@link MethodInterceptor} that records every invocation and wraps
     * the return value so the test can verify interception took place.
     */
    public static class RecordingInterceptor implements MethodInterceptor {

        private int invocationCount;
        private String lastMethodName;

        @Override
        public Object invoke(MethodInvocation invocation) throws Throwable {
            invocationCount++;
            lastMethodName = invocation.getMethod().getName();
            Object result = invocation.proceed();
            return "[intercepted] " + result;
        }

        public int getInvocationCount() {
            return invocationCount;
        }

        public String getLastMethodName() {
            return lastMethodName;
        }
    }

    // -------------------- helper to build AdvisedSupport --------------------

    private AdvisedSupport buildAdvisedSupport(MethodInterceptor interceptor,
                                               MethodMatcher methodMatcher) {
        GreetingServiceImpl target = new GreetingServiceImpl();
        TargetSource targetSource = new TargetSource(
                target, GreetingServiceImpl.class, GreetingService.class);

        AdvisedSupport advisedSupport = new AdvisedSupport();
        advisedSupport.setTargetSource(targetSource);
        advisedSupport.setMethodInterceptor(interceptor);
        if (methodMatcher != null) {
            advisedSupport.setMethodMatcher(methodMatcher);
        }
        return advisedSupport;
    }

    // ======================= JDK dynamic proxy tests =======================

    @Test
    public void testJdkDynamicAopProxy_interceptsMethodCall() {
        RecordingInterceptor interceptor = new RecordingInterceptor();
        AdvisedSupport advisedSupport = buildAdvisedSupport(interceptor, null);

        // Set a matcher that matches everything so interception fires.
        advisedSupport.setMethodMatcher(new MethodMatcher() {
            @Override
            public boolean matches(Method method, Class targetClass) {
                return true;
            }
        });

        JdkDynamicAopProxy proxy = new JdkDynamicAopProxy(advisedSupport);
        GreetingService service = (GreetingService) proxy.getProxy();

        String result = service.greet("World");

        Assert.assertEquals("[intercepted] Hello, World", result);
        Assert.assertEquals(1, interceptor.getInvocationCount());
        Assert.assertEquals("greet", interceptor.getLastMethodName());
    }

    @Test
    public void testJdkDynamicAopProxy_skipsInterceptionWhenMethodNotMatched() {
        RecordingInterceptor interceptor = new RecordingInterceptor();
        AdvisedSupport advisedSupport = buildAdvisedSupport(interceptor, null);

        // Matcher that matches nothing
        advisedSupport.setMethodMatcher(new MethodMatcher() {
            @Override
            public boolean matches(Method method, Class targetClass) {
                return false;
            }
        });

        JdkDynamicAopProxy proxy = new JdkDynamicAopProxy(advisedSupport);
        GreetingService service = (GreetingService) proxy.getProxy();

        String result = service.greet("World");

        // Interception should NOT have happened
        Assert.assertEquals("Hello, World", result);
        Assert.assertEquals(0, interceptor.getInvocationCount());
    }

    // ======================== CGLIB proxy tests =============================

    @Test
    public void testCglib2AopProxy_interceptsMethodCall() {
        RecordingInterceptor interceptor = new RecordingInterceptor();
        AdvisedSupport advisedSupport = buildAdvisedSupport(interceptor, null);

        // null MethodMatcher -> Cglib2AopProxy intercepts all methods
        Cglib2AopProxy proxy = new Cglib2AopProxy(advisedSupport);
        GreetingService service = (GreetingService) proxy.getProxy();

        String result = service.greet("Spring");

        Assert.assertEquals("[intercepted] Hello, Spring", result);
        Assert.assertEquals(1, interceptor.getInvocationCount());
        Assert.assertEquals("greet", interceptor.getLastMethodName());
    }

    @Test
    public void testCglib2AopProxy_skipsInterceptionWhenMethodNotMatched() {
        RecordingInterceptor interceptor = new RecordingInterceptor();
        AdvisedSupport advisedSupport = buildAdvisedSupport(interceptor, null);

        advisedSupport.setMethodMatcher(new MethodMatcher() {
            @Override
            public boolean matches(Method method, Class targetClass) {
                return false;
            }
        });

        Cglib2AopProxy proxy = new Cglib2AopProxy(advisedSupport);
        GreetingService service = (GreetingService) proxy.getProxy();

        String result = service.greet("Spring");

        Assert.assertEquals("Hello, Spring", result);
        Assert.assertEquals(0, interceptor.getInvocationCount());
    }

    // ====================== ProxyFactory test ==============================

    @Test
    public void testProxyFactory_createsWorkingProxy() {
        RecordingInterceptor interceptor = new RecordingInterceptor();

        GreetingServiceImpl target = new GreetingServiceImpl();
        TargetSource targetSource = new TargetSource(
                target, GreetingServiceImpl.class, GreetingService.class);

        ProxyFactory proxyFactory = new ProxyFactory();
        proxyFactory.setTargetSource(targetSource);
        proxyFactory.setMethodInterceptor(interceptor);

        GreetingService service = (GreetingService) proxyFactory.getProxy();

        String result = service.greet("Proxy");
        Assert.assertEquals("[intercepted] Hello, Proxy", result);
        Assert.assertEquals(1, interceptor.getInvocationCount());
    }

    // ================= Advisor + Pointcut integration test =================

    @Test
    public void testAdvisorWithAspectJPointcut() {
        // Build an AspectJExpressionPointcutAdvisor (implements Advisor)
        // Use a broad expression that matches any greet(..) method execution
        AspectJExpressionPointcutAdvisor advisor = new AspectJExpressionPointcutAdvisor();
        advisor.setExpression("execution(* *.greet(..))");

        RecordingInterceptor interceptor = new RecordingInterceptor();
        advisor.setAdvice(interceptor);

        // Verify the Advisor interface contract
        Assert.assertNotNull(advisor.getAdvice());
        Assert.assertNotNull(advisor.getPointcut());

        // Use the pointcut's class filter and method matcher
        Pointcut pointcut = advisor.getPointcut();
        boolean classMatches = pointcut.getClassFilter().matches(GreetingServiceImpl.class);
        Assert.assertTrue("Pointcut should match GreetingServiceImpl", classMatches);

        // Wire up AdvisedSupport using the advisor's method matcher
        GreetingServiceImpl target = new GreetingServiceImpl();
        TargetSource targetSource = new TargetSource(
                target, GreetingServiceImpl.class, GreetingService.class);

        AdvisedSupport advisedSupport = new AdvisedSupport();
        advisedSupport.setTargetSource(targetSource);
        advisedSupport.setMethodInterceptor(interceptor);
        advisedSupport.setMethodMatcher(pointcut.getMethodMatcher());

        // Create a JDK proxy and invoke
        JdkDynamicAopProxy proxy = new JdkDynamicAopProxy(advisedSupport);
        GreetingService service = (GreetingService) proxy.getProxy();

        String result = service.greet("AOP");
        Assert.assertEquals("[intercepted] Hello, AOP", result);
        Assert.assertEquals(1, interceptor.getInvocationCount());
    }

    @Test
    public void testAdvisorPointcutDoesNotMatchUnrelatedMethod() throws Exception {
        AspectJExpressionPointcutAdvisor advisor = new AspectJExpressionPointcutAdvisor();
        // Expression that only matches greet(..) methods
        advisor.setExpression("execution(* *.greet(..))");

        Pointcut pointcut = advisor.getPointcut();

        // String.class's toString() should NOT match the greet(..) method matcher
        boolean methodMatches = pointcut.getMethodMatcher().matches(
                String.class.getMethod("toString"), String.class);
        Assert.assertFalse("Pointcut should not match String.toString()", methodMatches);
    }

    // ============= Multiple invocations & argument passing =================

    @Test
    public void testMultipleInvocationsCounted() {
        RecordingInterceptor interceptor = new RecordingInterceptor();
        AdvisedSupport advisedSupport = buildAdvisedSupport(interceptor, null);

        ProxyFactory proxyFactory = new ProxyFactory();
        proxyFactory.setTargetSource(advisedSupport.getTargetSource());
        proxyFactory.setMethodInterceptor(interceptor);

        GreetingService service = (GreetingService) proxyFactory.getProxy();

        service.greet("A");
        service.greet("B");
        service.greet("C");

        Assert.assertEquals(3, interceptor.getInvocationCount());
    }
}
