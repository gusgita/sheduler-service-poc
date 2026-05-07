package com.bpm.scheduler.config;

import org.quartz.spi.TriggerFiredBundle;
import org.springframework.beans.BeansException;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.beans.PropertyAccessorFactory;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.boot.autoconfigure.quartz.SchedulerFactoryBeanCustomizer;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.quartz.SpringBeanJobFactory;

@Configuration
public class QuartzConfiguration {

    @Bean
    public SpringBeanJobFactory springBeanJobFactory(ApplicationContext applicationContext) {
        AutowiringSpringBeanJobFactory jobFactory = new AutowiringSpringBeanJobFactory();
        jobFactory.setApplicationContext(applicationContext);
        return jobFactory;
    }

    @Bean
    public SchedulerFactoryBeanCustomizer schedulerFactoryBeanCustomizer(SpringBeanJobFactory springBeanJobFactory) {
        return schedulerFactoryBean -> schedulerFactoryBean.setJobFactory(springBeanJobFactory);
    }

    static class AutowiringSpringBeanJobFactory extends SpringBeanJobFactory implements ApplicationContextAware {

        private ConfigurableListableBeanFactory beanFactory;

        @Override
        public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
            AutowireCapableBeanFactory autowireCapableBeanFactory = applicationContext.getAutowireCapableBeanFactory();
            if (!(autowireCapableBeanFactory instanceof ConfigurableListableBeanFactory configurableBeanFactory)) {
                throw new IllegalStateException("Quartz job factory requires a ConfigurableListableBeanFactory");
            }
            this.beanFactory = configurableBeanFactory;
        }

        @Override
        protected Object createJobInstance(TriggerFiredBundle bundle) throws Exception {
            Object job = beanFactory.createBean(bundle.getJobDetail().getJobClass());
            MutablePropertyValues propertyValues = new MutablePropertyValues();
            propertyValues.addPropertyValues(bundle.getJobDetail().getJobDataMap());
            propertyValues.addPropertyValues(bundle.getTrigger().getJobDataMap());

            if (isEligibleForPropertyPopulation(job)) {
                PropertyAccessorFactory.forBeanPropertyAccess(job).setPropertyValues(propertyValues, true);
            }

            return job;
        }
    }
}
