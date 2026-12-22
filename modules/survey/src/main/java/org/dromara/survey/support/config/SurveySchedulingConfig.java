package org.dromara.survey.support.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 启用 Spring 定时任务（草稿/临时附件/防御日志清理、审批超时扫描、事件投递）
 */
@Configuration
@EnableScheduling
public class SurveySchedulingConfig {
}
