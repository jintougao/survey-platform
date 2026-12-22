package org.dromara.common.core.lock;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 本地锁注解(单机进程内互斥)
 *
 * @author Lion Li
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface LocalLock {

    /**
     * 锁的key 默认使用方法全限定名
     */
    String key() default "";

    /**
     * 获取锁等待时间(毫秒) 默认3000
     */
    long acquireTimeout() default 3000;

}
