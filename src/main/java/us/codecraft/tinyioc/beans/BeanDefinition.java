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
		this.beanClassName = beanClassName;
		if (beanClassName == null || beanClassName.isEmpty()) {
			throw new IllegalArgumentException("Bean class name must not be null or empty");
		}
		// Reject class names that could be used for dangerous instantiation
		if (beanClassName.startsWith("java.lang.Runtime")
				|| beanClassName.startsWith("java.lang.ProcessBuilder")
				|| beanClassName.startsWith("java.lang.System")
				|| beanClassName.startsWith("java.io.")
				|| beanClassName.startsWith("java.net.")
				|| beanClassName.startsWith("javax.naming.")
				|| beanClassName.startsWith("javax.script.")) {
			throw new IllegalArgumentException("Bean class name is not allowed for security reasons: " + beanClassName);
		}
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
