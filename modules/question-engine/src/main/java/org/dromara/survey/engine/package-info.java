/**
 * 题目引擎（Maven 模块 {@code modules/question-engine}，无状态、可复用）
 *
 * <p>包结构见《满意度问卷系统设计》§2.5.1：</p>
 * <ul>
 *     <li>{@code question}：题型枚举 / 值对象 / handler SPI / 注册表 / {@code QuestionValidator} 门面，11 类题型 handler（0–10）</li>
 *     <li>{@code rule}：受限条件规则引擎（§5.10）</li>
 *     <li>{@code logic}：显式逻辑规则路径重算（§5.16）</li>
 *     <li>{@code param}：外部参数上下文模型与解析 SPI（§5.11）</li>
 *     <li>{@code i18n}：文案本地化钩子（§5.12）</li>
 *     <li>{@code spi}：文件引用校验 / 下载 URL 签名等外部能力回调</li>
 * </ul>
 *
 * <p><b>依赖约束</b>：仅依赖 common-core 与 Spring/Jackson；不得依赖 modules/survey、modules/system、
 * common-mybatis、common-satoken、common-web。模块保持无状态、可独立单测。</p>
 */
package org.dromara.survey.engine;
