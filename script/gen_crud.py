# -*- coding: utf-8 -*-
"""生成 VO + 通用 CRUD 服务/控制器（基于已生成的 DTO）"""
import io
import os
import re

ROOT = r"E:/workspace/中国移动/survey-platform/modules/survey/src/main/java/org/dromara/survey"

from gen_entities import TABLES

# (domain, Cls, basePath, permList, permWrite, permRemove, title, readonly)
GENERIC = [
    ("collect", "SurveyDeliveryRule", "/web/survey/delivery/rule", "survey:delivery:list", "survey:delivery:add", "survey:delivery:remove", "投放触发规则", False),
    ("collect", "SurveyChannelBind", "/web/survey/channel/bind", "survey:channel:list", "survey:channel:edit", "survey:channel:edit", "渠道承载配置", False),
    ("collect", "SurveyContact", "/web/object/contact", "survey:object:contact:list", "survey:object:contact:edit", "survey:object:contact:edit", "联系人名单", False),
    ("collect", "SurveyContactGroup", "/web/object/contact-group", "survey:object:group:list", "survey:object:group:edit", "survey:object:group:edit", "联系人组", False),
    ("collect", "SurveyContactField", "/web/object/contact-field", "survey:object:field:list", "survey:object:field:edit", "survey:object:field:edit", "联系人自定义字段", False),
    ("analysis", "SurveyPushTask", "/web/bi/push-task", "survey:bi:list", "survey:bi:push", "survey:bi:push", "BI 定时推送任务", False),
    ("analysis", "SurveyPushLog", "/web/bi/push-log", "survey:bi:list", None, None, "BI 推送日志", True),
    ("analysis", "SurveyJourney", "/web/journey", "survey:journey:list", "survey:journey:add", "survey:journey:remove", "患者旅程", False),
    ("analysis", "SurveyImportBatch", "/web/import/batch", "survey:import:list", None, None, "数据导入批次", True),
    ("operation", "SurveyTicketTriggerRule", "/web/ticket/trigger-rule", "survey:ticket:list", "survey:ticket:rule", "survey:ticket:rule", "建单触发规则", False),
    ("integration", "SurveyOpenCallLog", "/web/integration/open-call-log", "survey:integration:list", None, None, "开放平台调用日志", True),
    ("integration", "SurveyWebhookLog", "/web/integration/webhook/log", "survey:integration:list", None, None, "Webhook 推送日志", True),
]


def write(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with io.open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(content)


def read(path):
    return io.open(path, encoding="utf-8").read()


def dto_fields(domain, cls):
    src = read(os.path.join(ROOT, domain, "service", "dto", f"{cls}Dto.java"))
    fields = re.findall(r"^    private (\S+) (\w+);", src, re.M)
    return fields


def gen_vo(domain, cls):
    fields = dto_fields(domain, cls)
    types = {t for t, _ in fields}
    imports = ["io.github.linpeilie.annotations.AutoMapper", "lombok.Data",
               "java.io.Serial", "java.io.Serializable"]
    if "Date" in types:
        imports.append("java.util.Date")
    if "BigDecimal" in types:
        imports.append("java.math.BigDecimal")
    pkg = f"org.dromara.survey.{domain}.controller.web.vo"
    lines = [f"package {pkg};", ""]
    for imp in imports:
        lines.append(f"import {imp};")
    lines.append(f"import org.dromara.survey.{domain}.service.dto.{cls}Dto;")
    lines.append("")
    lines.append("/**")
    lines.append(f" * {cls} VO（出参 / 入参）")
    lines.append(" */")
    lines.append("@Data")
    lines.append(f"@AutoMapper(target = {cls}Dto.class)")
    lines.append(f"public class {cls}Vo implements Serializable {{")
    lines.append("    @Serial")
    lines.append("    private static final long serialVersionUID = 1L;")
    for t, name in fields:
        lines.append(f"    private {t} {name};")
    lines.append("}")
    lines.append("")
    write(os.path.join(ROOT, domain, "controller", "web", "vo", f"{cls}Vo.java"), "\n".join(lines))


def var_name(cls):
    return cls[:1].lower() + cls[1:]


def gen_crud(domain, cls, base_path, perm_list, perm_write, perm_remove, title, readonly):
    pkg = f"org.dromara.survey.{domain}"
    var = var_name(cls)
    # interface
    methods = [f"""    /** 分页 */
    Page<{cls}Dto> page({cls}Dto query, PageQuery pageQuery);

    /** 详情 */
    {cls}Dto get(Long id);"""]
    if not readonly:
        methods.append(f"""    /** 新增 */
    Long save({cls}Dto dto);

    /** 修改 */
    void update({cls}Dto dto);

    /** 删除 */
    void remove(List<Long> ids);""")
    iface = f"""package {pkg}.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import {pkg}.service.dto.{cls}Dto;

import java.util.List;

/**
 * {title} 服务
 */
public interface I{cls}Service {{

{chr(10).join(methods)}
}}
"""
    write(os.path.join(ROOT, domain, "service", f"I{cls}Service.java"), iface)

    # impl
    impl = f"""package {pkg}.service.impl;

import org.dromara.common.mybatis.core.page.PageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.survey.support.crud.AbstractCrudService;
import {pkg}.domain.{cls};
import {pkg}.mapper.{cls}Mapper;
import {pkg}.service.I{cls}Service;
import {pkg}.service.dto.{cls}Dto;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * {title} 服务实现
 */
@Service
public class {cls}ServiceImpl extends AbstractCrudService<{cls}Mapper, {cls}, {cls}Dto> implements I{cls}Service {{

    public {cls}ServiceImpl({cls}Mapper mapper) {{
        super(mapper, {cls}.class, {cls}Dto.class);
    }}
}}
"""
    write(os.path.join(ROOT, domain, "service", "impl", f"{cls}ServiceImpl.java"), impl)

    # controller
    vo_pkg = f"org.dromara.survey.{domain}.controller.web.vo"
    body = [f"""    /**
     * 分页
     */
    @SaCheckPermission("{perm_list}")
    @GetMapping("/page")
    public TableDataInfo<{cls}Vo> page({cls}Vo reqVo, PageQuery pageQuery) {{
        Page<{cls}Dto> page = {var}Service.page(VoConverter.toDto(reqVo, {cls}Dto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, {cls}Vo.class)));
    }}

    /**
     * 详情
     */
    @SaCheckPermission("{perm_list}")
    @GetMapping("/{{id}}")
    public R<{cls}Vo> getInfo(@PathVariable Long id) {{
        return R.ok(VoConverter.toVo({var}Service.get(id), {cls}Vo.class));
    }}"""]
    if not readonly:
        body.append(f"""    /**
     * 新增
     */
    @SaCheckPermission("{perm_write}")
    @Log(title = "{title}", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Long> add(@RequestBody {cls}Vo reqVo) {{
        return R.ok({var}Service.save(VoConverter.toDto(reqVo, {cls}Dto.class)));
    }}

    /**
     * 修改
     */
    @SaCheckPermission("{perm_write}")
    @Log(title = "{title}", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@RequestBody {cls}Vo reqVo) {{
        {var}Service.update(VoConverter.toDto(reqVo, {cls}Dto.class));
        return R.ok();
    }}

    /**
     * 删除
     */
    @SaCheckPermission("{perm_remove}")
    @Log(title = "{title}", businessType = BusinessType.DELETE)
    @DeleteMapping("/{{ids}}")
    public R<Void> remove(@PathVariable List<Long> ids) {{
        {var}Service.remove(ids);
        return R.ok();
    }}""")
    ctrl = f"""package {pkg}.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.support.crud.VoConverter;
import {vo_pkg}.{cls}Vo;
import {pkg}.service.I{cls}Service;
import {pkg}.service.dto.{cls}Dto;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * {title}
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("{base_path}")
public class {cls}Controller extends BaseController {{

    private final I{cls}Service {var}Service;

{chr(10).join(body)}
}}
"""
    write(os.path.join(ROOT, domain, "controller", "web", f"{cls}Controller.java"), ctrl)


def main():
    for table, (domain, cls) in TABLES.items():
        gen_vo(domain, cls)
    for spec in GENERIC:
        gen_crud(*spec)
    print("vo generated:", len(TABLES), "crud generated:", len(GENERIC))


if __name__ == "__main__":
    main()
