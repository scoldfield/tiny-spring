package us.codecraft.tinyioc.beans;

/**
 * bean的内容及元数据，保存在BeanFactory中，包装bean的实体
 * 
 * @author yihua.huang@dianping.com
 */
public class BeanDefinition {

	private Object bean;

	private Class beanClass;

	private String beanClassName;

	private PropertyValues propertyValues = new PropertyValues();

	public BeanDefinition() {
	}

	public void setBean(Object bean) {
		this.bean = bean;
	}

	public Class getBeanClass() {
		return beanClass;
	}

	public void setBeanClass(Class beanClass) {
		this.beanClass = beanClass;
	}

	public String getBeanClassName() {
		return beanClassName;
	}

	public void setBeanClassName(String beanClassName) {
		if (beanClassName == null || beanClassName.trim().isEmpty()) {
			throw new IllegalArgumentException("Bean class name must not be null or empty");
		}
		// Reject class names outside expected application packages to limit arbitrary class loading
		if (beanClassName.startsWith("java.lang.Runtime")
				|| beanClassName.startsWith("java.lang.ProcessBuilder")
				|| beanClassName.startsWith("java.lang.reflect.Proxy")
				|| beanClassName.startsWith("javax.naming.")
				|| beanClassName.startsWith("java.net.")
				|| beanClassName.startsWith("java.io.")
				|| beanClassName.startsWith("java.lang.Thread")) {
			throw new IllegalArgumentException("Bean class is not allowed for security reasons: " + beanClassName);
		}
		this.beanClassName = beanClassName;
		try {
			this.beanClass = Class.forName(beanClassName);
		} catch (ClassNotFoundException e) {
			throw new IllegalArgumentException("Bean class not found: " + beanClassName, e);
		}
	}

	public Object getBean() {
		return bean;
	}

	public PropertyValues getPropertyValues() {
		return propertyValues;
	}

	public void setPropertyValues(PropertyValues propertyValues) {
		this.propertyValues = propertyValues;
	}
}
