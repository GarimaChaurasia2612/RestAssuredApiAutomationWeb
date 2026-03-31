package com.framework.base;

import org.testng.IAnnotationTransformer;
import org.testng.annotations.ITestAnnotation;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * TestNG annotation transformer that automatically applies {@link RetryAnalyzer}
 * to every {@code @Test} method in the suite, so there is no need to annotate
 * each test class manually.
 *
 * <p>Register it as a listener in any suite XML file:
 * <pre>
 *   &lt;listener class-name="com.framework.base.RetryAnalyzerListener"/&gt;
 * </pre>
 */
public class RetryAnalyzerListener implements IAnnotationTransformer {

    @Override
    public void transform(ITestAnnotation annotation,
                          Class testClass,
                          Constructor testConstructor,
                          Method testMethod) {
        if (annotation.getRetryAnalyzerClass() == null) {
            annotation.setRetryAnalyzer(RetryAnalyzer.class);
        }
    }
}
